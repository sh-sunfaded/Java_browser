package javabrowser.server

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Path
import java.util.concurrent.Executors

/** 起動: `sbt server/run` (引数 `--port 8080 --problems problems`) */
object Main:
  def main(args: Array[String]): Unit =
    val opts        = parseArgs(args.toList)
    val port        = opts.get("port").flatMap(_.toIntOption).getOrElse(8080)
    val problemsDir = Path.of(opts.getOrElse("problems", "problems"))
    val host        = "127.0.0.1" // 任意のコードを実行するため、外部には公開しない

    val repo   = ProblemRepository.load(problemsDir)
    val runner   = new JavaRunner()
    val grader   = new Grader(runner)
    val debugger = new Debugger(runner)

    val server = HttpServer.create(new InetSocketAddress(host, port), 0)
    server.createContext("/api/", new HttpApi(repo, grader, runner, debugger))
    server.createContext("/", new StaticFiles)
    server.setExecutor(Executors.newFixedThreadPool(16))
    server.start()

    println(s"問題を ${repo.problems.size} 問読み込みました (${problemsDir.toAbsolutePath.normalize})")
    println(s"ブラウザで http://localhost:$port/ を開いてください (終了は Ctrl+C)")
    Runtime.getRuntime.addShutdownHook(new Thread(() => server.stop(0)))

  private def parseArgs(args: List[String]): Map[String, String] =
    args.sliding(2, 2).collect { case List(k, v) if k.startsWith("--") => k.drop(2) -> v }.toMap
