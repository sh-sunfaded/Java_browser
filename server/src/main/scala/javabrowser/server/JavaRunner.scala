package javabrowser.server

import java.io.{ByteArrayOutputStream, InputStream, OutputStream, StringWriter}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.util.Locale
import java.util.concurrent.{Semaphore, TimeUnit}
import javax.tools.{Diagnostic as JDiagnostic, DiagnosticCollector, JavaFileObject, ToolProvider}
import scala.jdk.CollectionConverters.*
import scala.util.Using

import javabrowser.shared.*

/** コンパイル結果のクラス出力先と、実行するメインクラス名 */
final case class Compiled(classDir: Path, mainClass: String)

/** 実行に関する設定 */
final case class RunnerConfig(
    release: String = "17",        // javac --release (Java Silver SE 17 相当)
    timeoutMillis: Long = 5000,    // 1 回の実行の制限時間
    maxOutputBytes: Int = 64 * 1024,
    maxHeap: String = "256m",
    maxParallel: Int = 2
)

/** 受け取った Java ソースを一時ディレクトリでコンパイルし、別プロセスの JVM で実行する。
  *
  * 解答者のコードをそのまま実行するため、ローカル (127.0.0.1) での利用を前提とする。
  */
final class JavaRunner(config: RunnerConfig = RunnerConfig()):
  private val compiler = Option(ToolProvider.getSystemJavaCompiler)
    .getOrElse(throw new IllegalStateException("Java コンパイラが見つかりません。JRE ではなく JDK で起動してください。"))

  private val inspector = new CodeInspector(compiler, config.release)
  private val javaBin  = Path.of(System.getProperty("java.home"), "bin", "java").toString
  private val permits  = new Semaphore(config.maxParallel, true)
  private val PackageR = """(?m)^\s*package\s+([\w.]+)\s*;""".r

  /** コンパイルして成功すれば、出力先ディレクトリを渡して `body` を呼ぶ */
  def withCompiled[A](code: String)(body: (CompileResult, Option[Compiled]) => A): A =
    val (result, compiled, workDir) = compileKeep(code, debugInfo = false)
    try body(result, compiled)
    finally deleteRecursively(workDir)

  /** 入力中の検査 (コードインスペクション): 解析だけ行い、エラー・警告・改善のヒントを返す */
  def check(code: String): CompileResult =
    inspector.inspect(code)

  /** コンパイルし、作業ディレクトリを残したまま返す (デバッグ用。後で `cleanup` を呼ぶこと) */
  def compileKeep(code: String, debugInfo: Boolean): (CompileResult, Option[Compiled], Path) =
    val workDir = Files.createTempDirectory("javabrowser-")
    try
      val result = compile(code, workDir, debugInfo)
      val main   = PackageR.findFirstMatchIn(code).map(_.group(1) + ".Main").getOrElse("Main")
      (result, Option.when(result.success)(Compiled(workDir.resolve("classes"), main)), workDir)
    catch
      case e: Throwable =>
        deleteRecursively(workDir)
        throw e

  def cleanup(workDir: Path): Unit = deleteRecursively(workDir)

  private def compile(code: String, workDir: Path, debugInfo: Boolean): CompileResult =
    val srcDir   = Files.createDirectories(workDir.resolve("src"))
    val classDir = Files.createDirectories(workDir.resolve("classes"))
    val source   = srcDir.resolve("Main.java")
    Files.writeString(source, code, StandardCharsets.UTF_8)

    val diagnostics = new DiagnosticCollector[JavaFileObject]
    Using.resource(compiler.getStandardFileManager(diagnostics, Locale.JAPAN, StandardCharsets.UTF_8)) { fm =>
      val units   = fm.getJavaFileObjects(source.toFile)
      val options = List("-d", classDir.toString, "--release", config.release, "-encoding", "UTF-8", "-Xlint:unchecked") ++
        (if debugInfo then List("-g") else Nil) // ローカル変数名をデバッガで見られるようにする
      val out     = new StringWriter
      val ok      = compiler.getTask(out, fm, diagnostics, options.asJava, null, units).call().booleanValue
      val list = diagnostics.getDiagnostics.asScala.toList.map { d =>
        Diagnostic(
          kind = d.getKind match
            case JDiagnostic.Kind.ERROR => "error"
            case JDiagnostic.Kind.WARNING | JDiagnostic.Kind.MANDATORY_WARNING => "warning"
            case _ => "note"
          ,
          line = d.getLineNumber,
          column = d.getColumnNumber,
          message = d.getMessage(Locale.JAPAN),
          start = d.getStartPosition,
          end = d.getEndPosition
        )
      }
      val extra = out.toString.trim
      CompileResult(ok, if extra.isEmpty then list else list :+ Diagnostic("note", -1, -1, extra))
    }

  /** コンパイル済みのクラスを実行する */
  def execute(compiled: Compiled, stdin: String, args: List[String]): Execution =
    permits.acquire()
    try executeNow(compiled, stdin, args)
    finally permits.release()

  /** 解答者のプログラムを起動する JVM のコマンド */
  def javaCommand(compiled: Compiled, args: List[String], jvmOptions: List[String] = Nil): List[String] =
    List(
      javaBin,
      s"-Xmx${config.maxHeap}",
      "-Xss8m",
      "-XX:+UseSerialGC",
      "-XX:TieredStopAtLevel=1", // 短いプログラムの起動を速くする
      "-Dfile.encoding=UTF-8",
      "-Dstdout.encoding=UTF-8",
      "-Dstderr.encoding=UTF-8",
      "-Duser.language=ja",
      "-cp",
      compiled.classDir.toString
    ) ++ jvmOptions ++ (compiled.mainClass :: args)

  /** プロセスを起動し、標準入力を渡して、標準出力・標準エラーを読み取るスレッドを動かす */
  def startProcess(compiled: Compiled, command: List[String], stdin: String): RunningProcess =
    val pb = new ProcessBuilder(command.asJava).directory(compiled.classDir.toFile)
    // 親プロセスの JVM オプションが「Picked up ...」として標準エラーに出ないようにする
    pb.environment().remove("JAVA_TOOL_OPTIONS")
    pb.environment().remove("_JAVA_OPTIONS")
    pb.environment().remove("JDK_JAVA_OPTIONS")

    val process = pb.start()
    val stdout  = new LimitedBuffer(config.maxOutputBytes)
    val stderr  = new LimitedBuffer(config.maxOutputBytes)
    val threads = List(
      daemon(() => pump(process.getInputStream, stdout)),
      daemon(() => pump(process.getErrorStream, stderr)),
      daemon { () =>
        try Using.resource(process.getOutputStream)(_.write(stdin.getBytes(StandardCharsets.UTF_8)))
        catch case _: java.io.IOException => () // 入力を読まずに終了した場合
      }
    )
    RunningProcess(process, stdout, stderr, threads)

  private def executeNow(compiled: Compiled, stdin: String, args: List[String]): Execution =
    val started = System.nanoTime()
    val running = startProcess(compiled, javaCommand(compiled, args), stdin)
    import running.{process, stdout, stderr, threads}
    val finished = process.waitFor(config.timeoutMillis, TimeUnit.MILLISECONDS)
    if !finished then
      process.descendants().forEach(_.destroyForcibly())
      process.destroyForcibly()
      process.waitFor(2, TimeUnit.SECONDS)
    threads.foreach(_.join(1000))
    val millis = (System.nanoTime() - started) / 1000000

    Execution(
      stdout = stdout.text,
      stderr = stderr.text,
      exitCode = if finished then process.exitValue() else -1,
      timedOut = !finished,
      truncated = stdout.truncated || stderr.truncated,
      millis = millis
    )

  private def daemon(f: () => Unit): Thread =
    val t = new Thread(() => f())
    t.setDaemon(true)
    t.start()
    t

  private def pump(in: InputStream, out: OutputStream): Unit =
    try in.transferTo(out)
    catch case _: java.io.IOException => ()

  private def deleteRecursively(p: Path): Unit =
    if Files.exists(p) then
      Using.resource(Files.walk(p))(_.iterator.asScala.toList).reverse.foreach(Files.deleteIfExists)

/** 起動したプロセスと、その出力の読み取り先 */
final case class RunningProcess(process: Process, stdout: LimitedBuffer, stderr: LimitedBuffer, threads: List[Thread]):
  /** 子孫プロセスも含めて強制終了する */
  def kill(): Unit =
    process.descendants().forEach(_.destroyForcibly())
    process.destroyForcibly()

/** 上限を超えた分は捨てる出力バッファ (無限ループの print 対策) */
final class LimitedBuffer(limit: Int) extends OutputStream:
  private val buf         = new ByteArrayOutputStream
  @volatile var truncated = false

  override def write(b: Int): Unit = synchronized {
    if buf.size < limit then buf.write(b) else truncated = true
  }
  override def write(b: Array[Byte], off: Int, len: Int): Unit = synchronized {
    val room = limit - buf.size
    if room >= len then buf.write(b, off, len)
    else
      if room > 0 then buf.write(b, off, room)
      truncated = true
  }
  def text: String = synchronized(new String(buf.toByteArray, StandardCharsets.UTF_8))
