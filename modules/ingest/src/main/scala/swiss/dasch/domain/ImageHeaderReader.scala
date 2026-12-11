/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package swiss.dasch.domain

import zio.UIO
import zio.ZIO
import zio.nio.file.Path

import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.ImageIO
import javax.imageio.stream.FileImageInputStream
import scala.annotation.tailrec
import scala.util.Using

/** Reads an image's width and height from its header, without decoding any pixels. */
object ImageHeaderReader {

  private val jp2Signature = Array[Byte](0, 0, 0, 12, 'j', 'P', ' ', ' ', 0x0d, 0x0a, 0x87.toByte, 0x0a)

  /** `None` when the file is not a readable TIFF, BigTIFF, PNG, JPEG, JP2 or JPX header. */
  def read(path: Path): UIO[Option[Dimensions]] =
    ZIO
      .attemptBlocking(readBlocking(path.toFile))
      .tapErrorCause(
        ZIO.logWarningCause(s"Image header of $path is unreadable; with a pixel limit set, the image is rejected", _),
      )
      .orElseSucceed(None)

  private def readBlocking(file: java.io.File): Option[Dimensions] =
    Using.resource(new RandomAccessFile(file, "r")) { raf =>
      val head = new Array[Byte](raf.length().min(jp2Signature.length.toLong).toInt)
      raf.readFully(head)
      if (head.sameElements(jp2Signature)) readJp2(raf, jp2Signature.length, raf.length())
      else bigTiffByteOrder(head).map(readBigTiff(raf, _)).getOrElse(readWithImageIo(file))
    }

  /** ImageIO returns a TIFF LONG width or height as a signed Int; the value is unsigned. */
  private def readWithImageIo(file: java.io.File): Option[Dimensions] =
    Using.resource(new FileImageInputStream(file)) { stream =>
      val readers = ImageIO.getImageReaders(stream)
      Option.when(readers.hasNext)(readers.next()).flatMap { reader =>
        try {
          reader.setInput(stream, true, true)
          dimensions(Integer.toUnsignedLong(reader.getWidth(0)), Integer.toUnsignedLong(reader.getHeight(0)))
        } finally reader.dispose()
      }
    }

  /**
   * A TIFF over 4 GB is a BigTIFF (magic 43), which the JDK's TIFF reader does not recognise, so its header is read
   * here: byte order, 43, offset size 8, 0, then the first IFD's offset as an unsigned 64-bit value.
   */
  private def bigTiffByteOrder(head: Array[Byte]): Option[ByteOrder] =
    if (head.length < 8) None
    else {
      val order =
        if (head(0) == 'I' && head(1) == 'I') Some(ByteOrder.LITTLE_ENDIAN)
        else if (head(0) == 'M' && head(1) == 'M') Some(ByteOrder.BIG_ENDIAN)
        else None
      order.filter { o =>
        val b = ByteBuffer.wrap(head, 0, 8).order(o)
        b.getShort(2) == 43 && b.getShort(4) == 8 && b.getShort(6) == 0
      }
    }

  private val bigTiffEntrySize = 20

  /** An image's first IFD holds a few dozen entries; more means a corrupt or crafted file. */
  private val maxBigTiffEntries = 4096L

  /**
   * ImageWidth (256) and ImageLength (257) from the first IFD; SHORT, LONG or LONG8 with a count of 1, so the value is
   * inline in the entry. Any other count makes the field an offset, and the dimension is treated as unreadable.
   */
  private def readBigTiff(raf: RandomAccessFile, order: ByteOrder): Option[Dimensions] = {
    val length                                      = raf.length()
    def read(pos: Long, n: Int): Option[ByteBuffer] =
      Option.when(pos >= 0 && n >= 0 && pos <= length - n) {
        val bytes = new Array[Byte](n)
        raf.seek(pos)
        raf.readFully(bytes)
        ByteBuffer.wrap(bytes).order(order)
      }
    for {
      ifd     <- read(8, 8).map(_.getLong(0))
      count   <- read(ifd, 8).map(_.getLong(0)).filter(c => c > 0 && c <= maxBigTiffEntries)
      entries <- read(ifd + 8, (count * bigTiffEntrySize).toInt)
      values   = (0 until count.toInt).flatMap { i =>
                 val at    = i * bigTiffEntrySize
                 val tag   = java.lang.Short.toUnsignedInt(entries.getShort(at))
                 val tpe   = entries.getShort(at + 2).toInt
                 val n     = entries.getLong(at + 4)
                 val value = tpe match {
                   case 3  => Some(java.lang.Short.toUnsignedLong(entries.getShort(at + 12)))
                   case 4  => Some(Integer.toUnsignedLong(entries.getInt(at + 12)))
                   case 16 => Some(entries.getLong(at + 12)).map(v => if (v < 0) Long.MaxValue else v)
                   case _  => None
                 }
                 value.filter(_ => n == 1 && (tag == 256 || tag == 257)).map(tag -> _)
               }.toMap
      width  <- values.get(256)
      height <- values.get(257)
      dim    <- dimensions(width, height)
    } yield dim
  }

  private val jp2h = boxType("jp2h")
  private val ihdr = boxType("ihdr")

  /** `jp2h` precedes the codestream in a valid file, so the walk gives up after a few boxes. */
  private val maxTopLevelBoxes = 16

  private def readJp2(raf: RandomAccessFile, start: Long, end: Long): Option[Dimensions] =
    findBox(raf, start, end, jp2h, maxTopLevelBoxes).flatMap { case (from, to) =>
      findBox(raf, from, to, ihdr, maxTopLevelBoxes).filter { case (f, t) => t - f >= 8 }.flatMap { case (f, _) =>
        raf.seek(f)
        val height = raf.readInt()
        val width  = raf.readInt()
        dimensions(Integer.toUnsignedLong(width), Integer.toUnsignedLong(height))
      }
    }

  /** The content range of the first box of `tpe` among the boxes in `[pos, end)`. */
  @tailrec
  private def findBox(raf: RandomAccessFile, pos: Long, end: Long, tpe: Int, boxesLeft: Int): Option[(Long, Long)] =
    if (boxesLeft == 0 || pos + 8 > end) None
    else {
      raf.seek(pos)
      val lbox       = Integer.toUnsignedLong(raf.readInt())
      val tbox       = raf.readInt()
      val (len, hdr) =
        if (lbox == 1) (raf.readLong(), 16L)
        else if (lbox == 0) (end - pos, 8L)
        else (lbox, 8L)
      if (len < hdr || len > end - pos) None
      else if (tbox == tpe) Some((pos + hdr, pos + len))
      else findBox(raf, pos + len, end, tpe, boxesLeft - 1)
    }

  /**
   * A width or height above `Int.MaxValue` is clamped so the pixel count still exceeds any practical limit; such an
   * image must not fall through to `None`, which skips the check.
   */
  private def dimensions(width: Long, height: Long): Option[Dimensions] =
    Dimensions.from(width.min(Int.MaxValue).toInt, height.min(Int.MaxValue).toInt).toOption

  private def boxType(name: String): Int = name.getBytes("US-ASCII").foldLeft(0)((acc, b) => (acc << 8) | (b & 0xff))
}
