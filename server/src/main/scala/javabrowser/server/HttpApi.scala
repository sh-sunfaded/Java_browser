package javabrowser.server

import com.sun.net.httpserver.{HttpExchange, HttpHandler}
import java.nio.charset.StandardCharsets
import scala.util.control.NonFatal
import upickle.default.{ReadWriter, read, write}

import javabrowser.shared.*

/** REST API
  *
  *   - GET  /api/chapters            章と問題の一覧
  *   - GET  /api/problems/{id}       問題の詳細
  *   - GET  /api/problems/{id}/answer 模範解答と解説
  *   - POST /api/run                 自由実行
  *   - POST /api/submit              提出 (全テストケースで採点)
  *   - POST /api/check               入力中のエラー検査 (コンパイルのみ)
  *   - POST /api/debug/start         デバッグ開始
  *   - POST /api/debug/{sessionId}   デバッグ中の操作 (続行・ステップ実行・停止など)
  */
final class HttpApi(repo: ProblemRepository, grader: Grader, runner: JavaRunner, debugger: Debugger) extends HttpHandler:
  private val MaxBody = 256 * 1024

  override def handle(ex: HttpExchange): Unit =
    try
      val path   = ex.getRequestURI.getPath.stripPrefix("/api").split('/').filter(_.nonEmpty).toList
      val method = ex.getRequestMethod
      (method, path) match
        case ("GET", List("chapters")) =>
          respond(ex, 200, repo.chapterInfos)
        case ("GET", List("problems", id)) =>
          repo.find(id) match
            case Some(p) => respond(ex, 200, repo.detail(p))
            case None    => notFound(ex)
        case ("GET", List("problems", id, "answer")) =>
          repo.find(id) match
            case Some(p) => respond(ex, 200, Answer(p.answerCode, p.explanation))
            case None    => notFound(ex)
        case ("POST", List("run")) =>
          val req = read[RunRequest](body(ex))
          respond(ex, 200, grader.run(req))
        case ("POST", List("submit")) =>
          val req = read[SubmitRequest](body(ex))
          repo.find(req.problemId) match
            case Some(p) => respond(ex, 200, grader.submit(p, req.code))
            case None    => notFound(ex)
        case ("POST", List("check")) =>
          val req = read[CheckRequest](body(ex))
          respond(ex, 200, runner.check(req.code))
        case ("POST", List("debug", "start")) =>
          val req = read[DebugStartRequest](body(ex))
          respond(ex, 200, debugger.start(req))
        case ("POST", List("debug", id)) =>
          val cmd = read[DebugCommand](body(ex))
          debugger.command(id, cmd) match
            case Some(state) => respond(ex, 200, state)
            case None        => respond(ex, 404, ErrorResponse("デバッグは終了しています。もう一度「デバッグ」を押してください。"))
        case _ =>
          notFound(ex)
    catch
      case e: upickle.core.AbortException => respond(ex, 400, ErrorResponse(s"リクエストの形式が正しくありません: ${e.getMessage}"))
      case e: ujson.ParseException        => respond(ex, 400, ErrorResponse(s"JSON を解釈できません: ${e.getMessage}"))
      case e: TooLarge                    => respond(ex, 413, ErrorResponse(e.getMessage))
      case NonFatal(e) =>
        e.printStackTrace()
        respond(ex, 500, ErrorResponse(s"サーバ内部エラー: ${e.getMessage}"))
    finally ex.close()

  private final class TooLarge extends RuntimeException("リクエストが大きすぎます")

  private def body(ex: HttpExchange): String =
    val bytes = ex.getRequestBody.readNBytes(MaxBody + 1)
    if bytes.length > MaxBody then throw new TooLarge
    new String(bytes, StandardCharsets.UTF_8)

  private def notFound(ex: HttpExchange): Unit =
    respond(ex, 404, ErrorResponse("見つかりません"))

  private def respond[A: ReadWriter](ex: HttpExchange, status: Int, value: A): Unit =
    val bytes = write(value).getBytes(StandardCharsets.UTF_8)
    ex.getResponseHeaders.set("Content-Type", "application/json; charset=utf-8")
    ex.getResponseHeaders.set("Cache-Control", "no-store")
    ex.sendResponseHeaders(status, bytes.length.toLong)
    ex.getResponseBody.write(bytes)

/** クラスパス上の public/ 以下を静的ファイルとして返す */
final class StaticFiles extends HttpHandler:
  private val types = Map(
    "html" -> "text/html; charset=utf-8",
    "js"   -> "text/javascript; charset=utf-8",
    "css"  -> "text/css; charset=utf-8",
    "map"  -> "application/json; charset=utf-8",
    "svg"  -> "image/svg+xml"
  )

  override def handle(ex: HttpExchange): Unit =
    try
      val raw  = ex.getRequestURI.getPath
      val path = if raw == "/" || raw.isEmpty then "/index.html" else raw
      val stream =
        if path.contains("..") then None
        else Option(getClass.getResourceAsStream("/public" + path))
      stream match
        case Some(in) =>
          val bytes = try in.readAllBytes() finally in.close()
          val ext   = path.drop(path.lastIndexOf('.') + 1)
          ex.getResponseHeaders.set("Content-Type", types.getOrElse(ext, "application/octet-stream"))
          ex.getResponseHeaders.set("Cache-Control", "no-cache")
          ex.sendResponseHeaders(200, bytes.length.toLong)
          ex.getResponseBody.write(bytes)
        case None =>
          val bytes = "Not Found".getBytes(StandardCharsets.UTF_8)
          ex.sendResponseHeaders(404, bytes.length.toLong)
          ex.getResponseBody.write(bytes)
    finally ex.close()
