/*
 * Copyright © 2021 - 2026 Swiss National Data and Service Center for the Humanities and/or DaSCH Service Platform contributors.
 * SPDX-License-Identifier: Apache-2.0
 */

package org.knora.webapi.store.triplestore.api

import sttp.client4.GenericRequest
import sttp.client4.StringBody
import sttp.client4.SttpClientException
import sttp.client4.httpclient.zio.HttpClientZioBackend
import sttp.client4.testing.ResponseStub
import sttp.model.StatusCode
import sttp.model.Uri
import zio.*

import java.net.SocketException
import java.nio.charset.StandardCharsets.UTF_8

import org.knora.webapi.config.AppConfig
import org.knora.webapi.config.Triplestore
import org.knora.webapi.messages.TestStringFormatter
import org.knora.webapi.store.triplestore.api.HeldFuseki.*
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.RawSparqlRequest
import org.knora.webapi.store.triplestore.api.TriplestoreService.Queries.Update
import org.knora.webapi.store.triplestore.impl.TriplestoreServiceLive
import org.knora.webapi.store.triplestore.impl.TriplestoreWriteQueue

final class HeldFuseki private (
  received: Ref[Chunk[Write]],
  committed: Ref[Chunk[String]],
  answers: Queue[Answer],
  taskAnswers: Queue[Answer],
  readAnswer: Ref[GenericRequest[?, ?] => Task[String]],
  onCommit: Ref[String => Task[Unit]],
) {
  val receivedWrites: UIO[Chunk[String]]                      = received.get.map(_.map(_.body))
  val readTimeouts: UIO[Chunk[Duration]]                      = received.get.map(_.map(_.readTimeout))
  def awaitReceived(count: Int): UIO[Unit]                    = received.get.repeatUntil(_.size >= count).unit
  def answer(answer: Answer): UIO[Unit]                       = answers.offer(answer).unit
  def answerTaskCheck(answer: Answer): UIO[Unit]              = taskAnswers.offer(answer).unit
  def answerReads(answer: Chunk[String] => String): UIO[Unit] = readAnswer.set(_ => committed.get.map(answer))

  private def backedBy(store: TriplestoreServiceInMemory): UIO[Unit] =
    onCommit.set(update => store.query(Update(update))) *>
      readAnswer.set { request =>
        val query = request.body match {
          case StringBody(form, _, _) => Uri.unsafeParse(s"http://localhost?$form").params.get("query").getOrElse("")
          case _                      => ""
        }
        store
          .rawQuery(RawSparqlRequest(query, request.header("Accept"), Map.empty))
          .mapBoth(e => new IllegalStateException(e.toString), answer => new String(answer.body, UTF_8))
      }

  private def client(config: Triplestore, fuseki: FusekiAvailability, queue: TriplestoreWriteQueue) = {
    val backend = HttpClientZioBackend.stub.whenAnyRequest.thenRespondF { request =>
      val path = request.uri.path
      if (path.contains("tasks")) taskAnswers.take.flatMap(respond(request, _, """{"finished":"now"}"""))
      else if (path.lastOption.contains("query"))
        readAnswer.get.flatMap(_(request)).map(ResponseStub.adjust(_))
      else {
        val body = request.body match {
          case StringBody(text, _, _) => text
          case _                      => path.mkString("/")
        }
        received.update(_ :+ Write(body, Duration.fromScala(request.options.readTimeout))) *>
          answers.take.flatMap { answer =>
            (onCommit.get.flatMap(_(body)) *> committed.update(_ :+ body)).when(answer == Answer.Success) *>
              respond(request, answer, """{"taskId":"1"}""")
          }
      }
    }
    TriplestoreServiceLive(config, backend, fuseki, TriplestoreServiceLive.ProbeBackend(backend), queue)
  }

  private def respond(request: GenericRequest[?, ?], answer: Answer, success: String) = answer match {
    case Answer.Success        => ZIO.succeed(ResponseStub.adjust(success))
    case Answer.Error          => ZIO.succeed(ResponseStub.adjust("error", StatusCode.InternalServerError))
    case Answer.Unknown        => ZIO.succeed(ResponseStub.adjust("not found", StatusCode.NotFound))
    case Answer.Unfinished     => ZIO.succeed(ResponseStub.adjust("{}"))
    case Answer.LostConnection => ZIO.fail(new SttpClientException.ReadException(request, new SocketException("reset")))
  }
}

object HeldFuseki {

  enum Answer {
    case Success, Error, Unknown, Unfinished, LostConnection
  }

  private final case class Write(body: String, readTimeout: Duration)

  val layer: ULayer[HeldFuseki & TriplestoreService & TriplestoreWriteQueue] =
    AppConfig.layer >>> ZLayer.fromZIOEnvironment {
      for {
        config      <- ZIO.serviceWith[Triplestore](c => c.copy(fuseki = c.fuseki.copy(allowCompaction = true)))
        fuseki      <- FusekiAvailability.make
        queue       <- TriplestoreWriteQueue.make
        received    <- Ref.make(Chunk.empty[Write])
        committed   <- Ref.make(Chunk.empty[String])
        answers     <- Queue.unbounded[Answer]
        taskAnswers <- Queue.unbounded[Answer]
        readAnswer  <- Ref.make((_: GenericRequest[?, ?]) =>
                        ZIO.succeed("""{"head":{"vars":[]},"results":{"bindings":[]}}"""): Task[String],
                      )
        onCommit <- Ref.make((_: String) => ZIO.unit: Task[Unit])
        held      = new HeldFuseki(received, committed, answers, taskAnswers, readAnswer, onCommit)
      } yield ZEnvironment(held, held.client(config, fuseki, queue), queue)
    }

  val withDataLayer: ULayer[HeldFuseki & TriplestoreService & TriplestoreWriteQueue] =
    layer.tap { env =>
      ZIO
        .serviceWithZIO[TriplestoreServiceInMemory](env.get[HeldFuseki].backedBy)
        .provide(TriplestoreServiceInMemory.emptyLayer, TestStringFormatter.layer)
    }
}
