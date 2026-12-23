/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import org.junit.runner.RunWith
import swiss.dasch.config.Configuration.StorageConfig
import swiss.dasch.test.SpecConfigurations
import swiss.dasch.test.SpecConstants.Projects.*
import zio.*
import zio.nio.file.Files
import zio.nio.file.Path
import zio.test.*

import org.knora.testrunner.DspZTestJUnitRunner

@RunWith(classOf[DspZTestJUnitRunner])
class AssetPlacementServiceSpec extends ZIOSpecDefault {

  private val shortcode  = nonExistentProject
  private val projectIri = "http://rdfh.ch/projects/0042"
  private val otherIri   = "http://rdfh.ch/projects/other"

  private val placement = ZIO.serviceWithZIO[AssetPlacementService]
  private val projects  = ZIO.serviceWithZIO[ProjectService]
  private val assets    = ZIO.serviceWith[StorageConfig](_.assetPath)

  private def write(file: Path, content: String) =
    ZIO.foreachDiscard(file.parent)(Files.createDirectories(_)) *>
      Files.writeBytes(file, Chunk.fromArray(content.getBytes))

  private def folderWith(files: (String, String)*) =
    Files
      .createTempDirectoryScoped(None, List.empty)
      .tap(dir => ZIO.foreachDiscard(files) { case (name, content) => write(dir / name, content) })

  private def contentOf(folder: Path) =
    Files
      .walk(folder)
      .filterZIO(Files.isRegularFile(_))
      .mapZIO(f => Files.readAllBytes(f).map(b => folder.relativize(f).toString -> new String(b.toArray)))
      .runCollect
      .map(_.toMap)
      .whenZIO(Files.exists(folder))
      .map(_.getOrElse(Map.empty))

  private val hiddenNames =
    assets.flatMap(Files.list(_).map(_.filename.toString).filter(_.startsWith(".")).runCollect.map(_.toSet))

  private val marker = ".imported-0042"

  private val placeSuite = suite("place")(
    test("moves every file into the project folder and leaves a marker until the import is confirmed") {
      for {
        source      <- folderWith("aa/bb/a.jpx" -> "a", ".hidden" -> "h")
        _           <- placement(_.place(shortcode, projectIri, source))
        placed      <- assets.map(_ / "0042").flatMap(contentOf)
        rest        <- contentOf(source)
        beforehand  <- hiddenNames
        _           <- placement(_.confirm(shortcode, projectIri))
        afterwards  <- hiddenNames
        stillPlaced <- assets.map(_ / "0042").flatMap(contentOf)
      } yield assertTrue(
        placed == Map("aa/bb/a.jpx" -> "a", ".hidden" -> "h"),
        rest.isEmpty,
        beforehand == Set(marker),
        afterwards.isEmpty,
        stillPlaced == placed,
      )
    },
    test("replaces all assets that an unconfirmed import of the same project left") {
      for {
        first  <- folderWith("aa/old.jpx" -> "old", "aa/both.jpx" -> "old")
        _      <- placement(_.place(shortcode, projectIri, first))
        second <- folderWith("aa/both.jpx" -> "new")
        _      <- placement(_.ensurePlaceable(shortcode, projectIri))
        _      <- placement(_.place(shortcode, projectIri, second))
        placed <- assets.map(_ / "0042").flatMap(contentOf)
        hidden <- hiddenNames
      } yield assertTrue(placed == Map("aa/both.jpx" -> "new"), hidden == Set(marker))
    },
    test("replaces an empty project folder and a partial copy of a killed import") {
      for {
        base   <- assets
        _      <- Files.createDirectories(base / "0042" / "aa")
        _      <- write(base / ".import-0042" / "partial.jpx", "partial")
        source <- folderWith("a.jpx" -> "a")
        _      <- placement(_.place(shortcode, projectIri, source))
        placed <- contentOf(base / "0042")
      } yield assertTrue(placed == Map("a.jpx" -> "a"))
    },
    test("a symbolic link fails it, and the project folder and the staging folder do not exist") {
      for {
        base    <- assets
        source  <- folderWith("a.jpx" -> "a")
        secret  <- folderWith("secret" -> "s")
        _       <- Files.createSymbolicLink(source / "link", secret / "secret")
        result  <- placement(_.place(shortcode, projectIri, source)).either
        project <- Files.exists(base / "0042")
        hidden  <- hiddenNames
      } yield assertTrue(result.isLeft, !project, hidden.isEmpty)
    },
  )

  private val foreignSuite = suite("assets that no failed import of the project left")(
    test("are kept, also when they are not marked at all or are only a hidden file") {
      for {
        base    <- assets
        _       <- write(base / "0042" / ".hidden", "mine")
        source  <- folderWith("a.jpx" -> "a")
        checked <- placement(_.ensurePlaceable(shortcode, projectIri)).either
        placed  <- placement(_.place(shortcode, projectIri, source)).either
        content <- contentOf(base / "0042")
        hidden  <- hiddenNames
      } yield assertTrue(
        checked == Left(AssetsBelongToAnother(shortcode, projectIri)),
        placed == checked,
        content == Map(".hidden" -> "mine"),
        hidden.isEmpty,
      )
    },
    test("are kept when the marker names another project, and confirming leaves that marker") {
      for {
        source  <- folderWith("a.jpx" -> "theirs")
        _       <- placement(_.place(shortcode, otherIri, source))
        checked <- placement(_.ensurePlaceable(shortcode, projectIri)).either
        _       <- placement(_.confirm(shortcode, projectIri))
        content <- assets.map(_ / "0042").flatMap(contentOf)
        hidden  <- hiddenNames
      } yield assertTrue(
        checked == Left(AssetsBelongToAnother(shortcode, projectIri)),
        content == Map("a.jpx" -> "theirs"),
        hidden == Set(marker),
      )
    },
  )

  private val leftoverSuite = suite("leftovers")(
    test("deleteLeftoverStagingFolders deletes only folders named .import-<shortcode>") {
      val kept = List(".import-0042x/f", ".import-abc/f", ".imported-0042", ".other/f", "0001/new", "import-0042/f")
      for {
        base <- assets
        _    <- ZIO.foreachDiscard(".import-0042/aa/f" :: ".import-00FF/f" :: ".import-0043" :: kept)(name =>
               write(base / name, "content"),
             )
        _        <- placement(_.deleteLeftoverStagingFolders)
        left     <- ZIO.foreach(kept)(name => Files.exists(base / name))
        folders  <- ZIO.foreach(List(".import-0042", ".import-00FF"))(name => Files.exists(base / name))
        fileKept <- Files.exists(base / ".import-0043")
      } yield assertTrue(left.forall(identity), !folders.contains(true), fileKept)
    },
    test("a staging folder and a marker are not listed as projects") {
      for {
        base   <- assets
        _      <- write(base / ".import-0042" / "aa" / "f", "content")
        _      <- write(base / marker, projectIri)
        listed <- projects(_.listAllProjects())
      } yield assertTrue(listed.map(_.shortcode) == Chunk(existingProject))
    },
    test("erasing a project deletes its marker") {
      for {
        source <- folderWith("a.jpx" -> "a")
        _      <- placement(_.place(shortcode, projectIri, source))
        _      <- projects(_.deleteProject(shortcode))
        hidden <- hiddenNames
        exists <- assets.map(_ / "0042").flatMap(Files.exists(_))
      } yield assertTrue(hidden.isEmpty, !exists)
    },
    test("erasing a project whose marker cannot be deleted fails and keeps the assets the marker vouches for") {
      for {
        base   <- assets
        _      <- write(base / "0042" / "aa" / "a.jpx", "a")
        _      <- write(base / marker / "not-empty", "")
        result <- projects(_.deleteProject(shortcode)).either
        kept   <- Files.exists(base / "0042" / "aa" / "a.jpx")
      } yield assertTrue(result.isLeft, kept)
    },
  )

  val spec = suite("AssetPlacementService")(placeSuite, foreignSuite, leftoverSuite).provideSome[Scope](
    AssetInfoServiceLive.layer,
    AssetPlacementService.layer,
    FileChecksumServiceLive.layer,
    MimeTypeGuesser.layer,
    ProjectService.layer,
    SpecConfigurations.ingestExecutorLayer,
    SpecConfigurations.storageConfigLayer,
    StorageServiceLive.layer,
  )
}
