/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.messages.util.rdf

import org.apache.jena
import sttp.model.MediaType
import sttp.tapir.CodecFormat

import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.StringReader
import java.io.StringWriter
import java.nio.file.Files
import java.nio.file.OpenOption
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import scala.util.Try

import dsp.errors.BadRequestException
import org.knora.webapi.IRI
import org.knora.webapi.Rendering
import org.knora.webapi.SchemaOptions
import org.knora.webapi.messages.StringFormatter

/**
 * A trait for supported RDF formats.
 */
sealed trait RdfFormat extends CodecFormat

/**
 * A trait for formats other than JSON-LD.
 */
sealed trait NonJsonLD extends RdfFormat {

  /**
   * `true` if this format supports pretty-printing.
   */
  def supportsPrettyPrinting: Boolean
}

/**
 * Represents a format that supports quads.
 */
sealed trait QuadFormat extends NonJsonLD

object RdfFormat {

  val default: RdfFormat = JsonLD

  val values: Seq[RdfFormat] = Seq(JsonLD, Turtle, TriG, RdfXml, NQuads)

  def from(mediaType: MediaType): Option[RdfFormat] = values
    .find(_.mediaType.equalsIgnoreParameters(mediaType))
}

/**
 * Represents JSON-LD format.
 */
case object JsonLD extends RdfFormat {
  override def toString: String = "JSON-LD"

  override val mediaType: MediaType = MediaType("application", "ld+json", None, Map.empty)
}

/**
 * Represents Turtle format.
 */
case object Turtle extends NonJsonLD {
  override def toString: String = "Turtle"

  override val mediaType: MediaType = MediaType.unsafeApply("text", "turtle")

  override val supportsPrettyPrinting: Boolean = true
}

/**
 * Represents TriG format.
 */
case object TriG extends QuadFormat {
  override def toString: String = "TriG"

  override val mediaType: MediaType = MediaType.unsafeApply("application", "trig")

  override val supportsPrettyPrinting: Boolean = true
}

/**
 * Represents RDF-XML format.
 */
case object RdfXml extends NonJsonLD {
  override def toString: String = "RDF/XML"

  override val mediaType: MediaType = MediaType.unsafeApply("application", "rdf+xml")

  override val supportsPrettyPrinting: Boolean = true
}

/**
 * Represents N-Quads format.
 */
case object NQuads extends QuadFormat {
  override def toString: String = "N-Quads"

  override val mediaType: MediaType = MediaType.unsafeApply("application", "n-quads")

  override val supportsPrettyPrinting: Boolean = false
}

/**
 * A trait for classes that process streams of RDF data.
 */
trait RdfStreamProcessor {

  /**
   * Signals the start of the RDF data.
   */
  def start(): Unit

  /**
   * Signals the end of the RDF data.
   */
  def finish(): Unit
}

/**
 * Represents a source of RDF data to be processed using an [[RdfStreamProcessor]].
 */
sealed trait RdfSource

/**
 * An [[RdfSource]] that reads RDF data from a string.
 *
 * @param rdfStr a string containing RDF data.
 */
case class RdfStringSource(rdfStr: String) extends RdfSource

/**
 * An [[RdfSource]] that reads data from an [[InputStream]].
 *
 * @param inputStream the input stream.
 */
case class RdfInputStreamSource(inputStream: InputStream) extends RdfSource

/**
 * Formats and parses RDF.
 */
object RdfFormatUtil {

  /**
   * Parses an RDF string to an [[RdfModel]].
   *
   * @param rdfStr    the RDF string to be parsed.
   * @param rdfFormat the format of the string.
   * @return the corresponding [[RdfModel]].
   */
  def parseToRdfModel(rdfStr: String, rdfFormat: RdfFormat)(implicit stringFormatter: StringFormatter): RdfModel =
    rdfFormat match {
      case JsonLD =>
        // Use JsonLDUtil to parse JSON-LD, and to convert the
        // resulting JsonLDDocument to an RdfModel.
        JsonLDUtil.parseJsonLD(rdfStr).toRdfModel

      case nonJsonLD: NonJsonLD =>
        // Use an implementation-specific function to parse other formats.
        parseNonJsonLDToRdfModel(rdfStr = rdfStr, rdfFormat = nonJsonLD)
    }

  /**
   * Converts an [[RdfModel]] to a string.
   *
   * @param rdfModel      the model to be formatted.
   * @param rdfFormat     the format to be used.
   * @param schemaOptions the schema options that were submitted with the request.
   * @param prettyPrint   if `true`, the output should be pretty-printed.
   * @return a string representation of the RDF model.
   */
  def format(
    rdfModel: RdfModel,
    rdfFormat: RdfFormat,
    schemaOptions: Set[Rendering] = Set.empty,
    prettyPrint: Boolean = true,
  )(implicit stringFormatter: StringFormatter): String =
    rdfFormat match {
      case JsonLD =>
        // Use JsonLDUtil to convert to JSON-LD.
        val jsonLDDocument: JsonLDDocument = JsonLDUtil.fromRdfModel(
          model = rdfModel,
          flatJsonLD = SchemaOptions.returnFlatJsonLD(schemaOptions),
        )

        // Format the document as a string.
        if (prettyPrint) {
          jsonLDDocument.toPrettyString()
        } else {
          jsonLDDocument.toCompactString()
        }

      case nonJsonLD: NonJsonLD =>
        // Some formats can't represent named graphs.
        if (rdfModel.getContexts.nonEmpty) {
          nonJsonLD match {
            case _: QuadFormat => ()
            case _             => throw BadRequestException(s"Named graphs are not supported in $rdfFormat")
          }
        }

        // Use an implementation-specific function to convert to formats other than JSON-LD.
        formatNonJsonLD(
          rdfModel = rdfModel,
          rdfFormat = nonJsonLD,
          prettyPrint = prettyPrint,
        )
    }

  /**
   * Reads RDF data in Turtle format from an [[RdfSource]], adds a named graph IRI to each statement,
   * and writes the result to a file in a format that supports quads. If the source is an input
   * stream, this method closes it before returning.
   *
   * @param rdfSource    the RDF data source.
   * @param graphIri     the named graph IRI to be added.
   * @param outputFile   the output file.
   * @param outputFormat the output file format.
   * @param openOption the open option for the output file, default is CREATE
   */
  def turtleToQuadsFile(
    rdfSource: RdfSource,
    graphIri: IRI,
    outputFile: Path,
    outputFormat: QuadFormat,
    openOption: OpenOption = StandardOpenOption.CREATE,
  ): Unit = {
    val bufferedFileOutputStream = new BufferedOutputStream(Files.newOutputStream(outputFile, openOption))
    val streamRDF                = new jena.riot.system.StreamRDF {
      val inner: jena.riot.system.StreamRDF = jena.riot.system.StreamRDFWriter.getWriterStream(
        bufferedFileOutputStream,
        RdfFormatUtil.rdfFormatToJenaParsingLang(outputFormat),
      )
      def processStatement(statement: JenaStatement): Unit =
        inner.quad(
          jena.sparql.core.Quad.create(
            jena.graph.NodeFactory.createURI(graphIri),
            JenaConversions.asJenaNode(statement.subj),
            JenaConversions.asJenaNode(statement.pred),
            JenaConversions.asJenaNode(statement.obj),
          ),
        )
      override def start(): Unit                                      = inner.start()
      override def base(s: String): Unit                              = {}
      override def prefix(prefixStr: String, namespace: String): Unit = inner.prefix(prefixStr, namespace)
      override def version(s: String): Unit                           = {}
      override def finish(): Unit                                     = inner.finish()
      override def triple(triple: jena.graph.Triple): Unit            =
        quad(jena.sparql.core.Quad.create(jena.sparql.core.Quad.defaultGraphIRI, triple))
      override def quad(quad: jena.sparql.core.Quad): Unit = processStatement(JenaStatement(quad))
    }

    // Build a parser.
    val parser = jena.riot.RDFParser.create()

    // Configure it to read from the input source.
    rdfSource match {
      case RdfStringSource(rdfStr)           => parser.source(new StringReader(rdfStr))
      case RdfInputStreamSource(inputStream) => parser.source(inputStream)
    }

    val parseTry: Try[Unit] = Try {
      // Add the other configuration and run the parser.
      parser
        .lang(jena.riot.RDFLanguages.TURTLE)
        .errorHandler(jena.riot.system.ErrorHandlerFactory.errorHandlerStrictNoLogging)
        .parse(streamRDF)
    }

    rdfSource match {
      case RdfInputStreamSource(inputStream) => inputStream.close()
      case _                                 => ()
    }
    bufferedFileOutputStream.close()

    parseTry.get
  }

  /**
   * Parses RDF in a format other than JSON-LD to an [[RdfModel]].
   *
   * @param rdfStr    the RDF string to be parsed.
   * @param rdfFormat the format of the string.
   * @return the corresponding [[RdfModel]].
   */
  private[rdf] def parseNonJsonLDToRdfModel(rdfStr: String, rdfFormat: NonJsonLD): RdfModel = {
    val jenaModel: JenaModel = JenaModelFactory.makeEmptyModel
    jena.riot.RDFParser
      .create()
      .source(new StringReader(rdfStr))
      .lang(RdfFormatUtil.rdfFormatToJenaParsingLang(rdfFormat))
      .errorHandler(jena.riot.system.ErrorHandlerFactory.errorHandlerStrictNoLogging)
      .parse(jenaModel.getDataset)
    jenaModel
  }

  /**
   * Converts an [[RdfModel]] to a string in a format other than JSON-LD.
   *
   * @param rdfModel    the model to be formatted.
   * @param rdfFormat   the format to be used.
   * @param prettyPrint if `true`, the output should be pretty-printed.
   * @return a string representation of the RDF model.
   */
  protected def formatNonJsonLD(rdfModel: RdfModel, rdfFormat: NonJsonLD, prettyPrint: Boolean): String = {

    val datasetGraph: jena.sparql.core.DatasetGraph = JenaConversions.asJenaDataset(rdfModel).asDatasetGraph
    val stringWriter: StringWriter                  = new StringWriter

    rdfFormat match {
      case Turtle =>
        val jenaRdfFormat: jena.riot.RDFFormat = if (prettyPrint) {
          jena.riot.RDFFormat.TURTLE_PRETTY
        } else {
          jena.riot.RDFFormat.TURTLE_FLAT
        }

        jena.riot.RDFDataMgr.write(stringWriter, datasetGraph.getDefaultGraph, jenaRdfFormat)

      case RdfXml =>
        val jenaRdfFormat: jena.riot.RDFFormat = if (prettyPrint) {
          jena.riot.RDFFormat.RDFXML_PRETTY
        } else {
          jena.riot.RDFFormat.RDFXML_PLAIN
        }

        jena.riot.RDFDataMgr.write(stringWriter, datasetGraph.getDefaultGraph, jenaRdfFormat)

      case TriG =>
        val jenaRdfFormat: jena.riot.RDFFormat = if (prettyPrint) {
          jena.riot.RDFFormat.TRIG_PRETTY
        } else {
          jena.riot.RDFFormat.TRIG_FLAT
        }

        jena.riot.RDFDataMgr.write(stringWriter, datasetGraph, jenaRdfFormat)

      case NQuads =>
        jena.riot.RDFDataMgr.write(stringWriter, datasetGraph, jena.riot.RDFFormat.NQUADS)
    }

    stringWriter.toString
  }

  def rdfFormatToJenaParsingLang(rdfFormat: NonJsonLD): jena.riot.Lang =
    rdfFormat match {
      case Turtle => jena.riot.RDFLanguages.TURTLE
      case TriG   => jena.riot.RDFLanguages.TRIG
      case RdfXml => jena.riot.RDFLanguages.RDFXML
      case NQuads => jena.riot.RDFLanguages.NQUADS
    }
}
