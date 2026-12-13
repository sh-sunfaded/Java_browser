package javabrowser.client

import org.scalajs.dom
import scala.concurrent.Future
import scala.concurrent.ExecutionContext.Implicits.global
import scala.scalajs.js
import scala.scalajs.js.Thenable.Implicits.*
import upickle.default.{ReadWriter, read, write}

import javabrowser.shared.*

/** サーバの REST API を呼ぶ */
object Api:
  def chapters(): Future[List[ChapterInfo]]        = get[List[ChapterInfo]]("/api/chapters")
  def problem(id: String): Future[ProblemDetail]   = get[ProblemDetail](s"/api/problems/${enc(id)}")
  def answer(id: String): Future[Answer]           = get[Answer](s"/api/problems/${enc(id)}/answer")
  def run(req: RunRequest): Future[RunResponse]    = post[RunRequest, RunResponse]("/api/run", req)
  def submit(req: SubmitRequest): Future[SubmitResponse] =
    post[SubmitRequest, SubmitResponse]("/api/submit", req)

  def check(code: String): Future[CompileResult] = post[CheckRequest, CompileResult]("/api/check", CheckRequest(code))
  def debugStart(req: DebugStartRequest): Future[DebugState] =
    post[DebugStartRequest, DebugState]("/api/debug/start", req)
  def debugCommand(sessionId: String, cmd: DebugCommand): Future[DebugState] =
    post[DebugCommand, DebugState](s"/api/debug/${enc(sessionId)}", cmd)

  private def enc(s: String): String = js.URIUtils.encodeURIComponent(s)

  private def get[A: ReadWriter](url: String): Future[A] =
    fetch(url, new dom.RequestInit { method = dom.HttpMethod.GET })

  private def post[A: ReadWriter, B: ReadWriter](url: String, body: A): Future[B] =
    val init = new dom.RequestInit {}
    init.method = dom.HttpMethod.POST
    init.body = write(body)
    init.headers = js.Dictionary("Content-Type" -> "application/json; charset=utf-8")
    fetch[B](url, init)

  private def fetch[A: ReadWriter](url: String, init: dom.RequestInit): Future[A] =
    for
      res  <- dom.fetch(url, init)
      text <- res.text()
    yield
      if res.ok then read[A](text)
      else
        val msg = scala.util.Try(read[ErrorResponse](text).error).getOrElse(text)
        throw new RuntimeException(s"${res.status}: $msg")
