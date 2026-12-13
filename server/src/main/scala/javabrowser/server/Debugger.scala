package javabrowser.server

import com.sun.jdi.*
import com.sun.jdi.connect.{Connector, ListeningConnector}
import com.sun.jdi.event.*
import com.sun.jdi.request.{BreakpointRequest, EventRequest, StepRequest}
import java.nio.file.{Files, Path}
import java.util.UUID
import java.util.concurrent.{ConcurrentHashMap, Executors, TimeUnit}
import scala.jdk.CollectionConverters.*
import scala.util.Using
import scala.util.control.NonFatal

import javabrowser.shared.*

/** デバッガの設定 */
final case class DebuggerConfig(
    maxSessions: Int = 3,
    waitMillis: Long = 2000,       // 1 回の要求で、一時停止・終了を待つ最大時間
    idleMillis: Long = 120_000,    // 画面からの操作がこの時間なければ終了させる
    maxRunMillis: Long = 30_000,   // 一時停止せずに動き続けてよい時間 (無限ループ対策)
    connectMillis: Long = 15_000   // JVM の起動を待つ時間
)

/** JDI (Java Debug Interface) を使ったデバッガ。
  *
  * デバッグ対象の JVM は、こちらが 127.0.0.1 で待ち受けているポートへ JDWP で接続してくる。
  * 画面とは短い HTTP 要求のくり返し (ポーリング) でやりとりする。
  */
final class Debugger(runner: JavaRunner, config: DebuggerConfig = DebuggerConfig()):
  private val sessions = new ConcurrentHashMap[String, DebugSession]()
  private val reaper = Executors.newSingleThreadScheduledExecutor { r =>
    val t = new Thread(r, "debug-reaper")
    t.setDaemon(true)
    t
  }
  reaper.scheduleWithFixedDelay(() => reap(), 5, 5, TimeUnit.SECONDS)

  def start(req: DebugStartRequest): DebugState =
    val (result, compiled, workDir) = runner.compileKeep(req.code, debugInfo = true)
    compiled match
      case None =>
        runner.cleanup(workDir)
        DebugState("", "compileError", result, -1, "", Nil, "", "", None, truncated = false)
      case Some(c) =>
        evictIfFull()
        val session = new DebugSession(UUID.randomUUID().toString, runner, config, c, workDir, result, req)
        sessions.put(session.id, session)
        session.launch()
        session.awaitPauseOrEnd()
        session.state

  def command(id: String, cmd: DebugCommand): Option[DebugState] =
    Option(sessions.get(id)).map { s =>
      s.command(cmd)
      s.state
    }

  private def evictIfFull(): Unit =
    val live = sessions.values.asScala.toList
    if live.size >= config.maxSessions then
      live.sortBy(_.lastUsed).take(live.size - config.maxSessions + 1).foreach(close)

  private def close(s: DebugSession): Unit =
    s.stop()
    sessions.remove(s.id)

  private def reap(): Unit =
    try
      val now = System.currentTimeMillis()
      sessions.values.asScala.foreach { s =>
        if now - s.lastUsed > config.idleMillis then close(s)
        else s.checkRunLimit(now)
      }
    catch case NonFatal(e) => e.printStackTrace()

/** 1 回分のデバッグ (1 つの JVM プロセス) */
private final class DebugSession(
    val id: String,
    runner: JavaRunner,
    config: DebuggerConfig,
    compiled: Compiled,
    workDir: Path,
    compileResult: CompileResult,
    req: DebugStartRequest
):
  private val ExcludedPackages = List("java.*", "javax.*", "jdk.*", "sun.*", "com.sun.*")
  private val MaxFrames        = 20

  /** 解答者のクラス (ネストしたクラスを含む) */
  private val userClasses: Set[String] =
    Using.resource(Files.walk(compiled.classDir))(_.iterator.asScala.toList)
      .filter(_.toString.endsWith(".class"))
      .map(p => compiled.classDir.relativize(p).toString.stripSuffix(".class").replace('/', '.').replace('\\', '.'))
      .toSet

  @volatile var lastUsed: Long = System.currentTimeMillis()

  // 以下の状態は this で同期する
  private var status       = "running"
  private var reason       = ""
  private var frames       = List.empty[DebugFrame]
  private var pausedThread = Option.empty[ThreadReference]
  private var exitCode     = Option.empty[Int]
  private var stopping     = false
  private var runningSince = System.currentTimeMillis()
  private var breakpoints  = req.breakpoints.toSet
  private var bpRequests   = List.empty[BreakpointRequest]
  private var vm: VirtualMachine            = null
  private var process: RunningProcess       = null

  // ------------------------------------------------------------------ 起動

  def launch(): Unit =
    try
      val connector = Bootstrap.virtualMachineManager().listeningConnectors().asScala
        .find(_.name == "com.sun.jdi.SocketListen")
        .getOrElse(throw new IllegalStateException("JDI のソケット接続が使えません"))
      val args = connector.defaultArguments()
      setArg(args, "localAddress", "127.0.0.1") // 外部からは接続させない
      setArg(args, "port", "0")
      setArg(args, "timeout", config.connectMillis.toString)
      val address = connector.startListening(args)
      try
        val jdwp = s"-agentlib:jdwp=transport=dt_socket,server=n,suspend=y,address=$address"
        process = runner.startProcess(compiled, runner.javaCommand(compiled, req.args, List(jdwp)), req.stdin)
        vm = connector.accept(args)
      finally connector.stopListening(args)
      setUpRequests()
      val t = new Thread(() => eventLoop(), s"debug-$id")
      t.setDaemon(true)
      t.start()
    catch
      case NonFatal(e) =>
        synchronized { reason = s"デバッガを起動できませんでした: ${e.getMessage}" }
        finish()

  private def setArg(args: java.util.Map[String, Connector.Argument], key: String, value: String): Unit =
    Option(args.get(key)).foreach(_.setValue(value))

  private def setUpRequests(): Unit =
    val erm = vm.eventRequestManager()
    val prepare = erm.createClassPrepareRequest()
    ExcludedPackages.foreach(prepare.addClassExclusionFilter)
    prepare.setSuspendPolicy(EventRequest.SUSPEND_ALL)
    prepare.enable()
    // 捕捉されなかった例外の発生地点で止める
    val exceptions = erm.createExceptionRequest(null, false, true)
    exceptions.setSuspendPolicy(EventRequest.SUSPEND_ALL)
    exceptions.enable()

  // ------------------------------------------------------------------ イベント処理

  private def eventLoop(): Unit =
    try
      var alive = true
      while alive do
        val set    = vm.eventQueue().remove()
        var resume = true
        set.asScala.foreach {
          case e: ClassPrepareEvent => onClassPrepare(e.referenceType)
          case e: BreakpointEvent =>
            val isStart = e.request.getProperty("start") != null
            if isStart then vm.eventRequestManager().deleteEventRequest(e.request)
            pauseAt(e.thread, if isStart then "プログラムの開始 (main メソッド)" else "ブレークポイント")
            resume = false
          case e: StepEvent =>
            vm.eventRequestManager().deleteEventRequest(e.request)
            pauseAt(e.thread, "ステップ実行")
            resume = false
          case e: ExceptionEvent =>
            if isUserException(e) then
              pauseAt(e.thread, s"例外 ${shortType(e.exception.referenceType.name)} が発生しました (捕捉されていません)")
              resume = false
          case _: VMDeathEvent | _: VMDisconnectEvent => alive = false
          case _                                      => ()
        }
        if alive && resume then set.resume()
    catch
      case _: VMDisconnectedException => ()
      case _: InterruptedException    => ()
      case NonFatal(e)                => e.printStackTrace()
    finish()

  private def onClassPrepare(rt: ReferenceType): Unit = synchronized {
    if userClasses(rt.name) then
      installBreakpoints(rt)
      // ブレークポイントがなければ main メソッドの先頭で止める
      if req.breakpoints.isEmpty && rt.name == compiled.mainClass then
        rt.methodsByName("main").asScala.find(_.isStatic).flatMap(m => Option(m.location)).foreach { loc =>
          val r = vm.eventRequestManager().createBreakpointRequest(loc)
          r.putProperty("start", true)
          r.setSuspendPolicy(EventRequest.SUSPEND_ALL)
          r.enable()
        }
  }

  private def installBreakpoints(rt: ReferenceType): Unit =
    val erm = vm.eventRequestManager()
    for line <- breakpoints do
      val locations =
        try rt.locationsOfLine(line).asScala.toList
        catch case _: AbsentInformationException => Nil
      // 1 つの行に複数の場所がある場合は、メソッドごとに最初の場所だけ
      locations.groupBy(_.method).values.map(_.minBy(_.codeIndex)).foreach { loc =>
        val r = erm.createBreakpointRequest(loc)
        r.setSuspendPolicy(EventRequest.SUSPEND_ALL)
        r.enable()
        bpRequests ::= r
      }

  private def updateBreakpoints(lines: Set[Int]): Unit =
    if lines != breakpoints && vm != null && status != "terminated" then
      breakpoints = lines
      val erm = vm.eventRequestManager()
      erm.deleteEventRequests(bpRequests.asJava)
      bpRequests = Nil
      vm.allClasses().asScala.filter(rt => userClasses(rt.name) && rt.isPrepared).foreach(installBreakpoints)

  private def isUserException(e: ExceptionEvent): Boolean =
    val name = e.exception.referenceType.name
    name != "java.lang.ClassNotFoundException" &&
    (try e.thread.frames().asScala.exists(f => userClasses(f.location.declaringType.name))
     catch case NonFatal(_) => false)

  // ------------------------------------------------------------------ 一時停止中の様子

  private def pauseAt(thread: ThreadReference, why: String): Unit = synchronized {
    val snapshot =
      try
        thread.frames().asScala.toList
          .filter(f => userClasses(f.location.declaringType.name))
          .take(MaxFrames)
          .map(frameOf)
      catch case NonFatal(e) => Nil
    frames = snapshot
    reason = why
    pausedThread = Some(thread)
    status = "paused"
    notifyAll()
  }

  private def frameOf(f: StackFrame): DebugFrame =
    val loc    = f.location
    val method = loc.method
    val locals =
      try
        f.visibleVariables().asScala.toList.map { v =>
          DebugVariable(v.name, shortType(v.typeName), ValueFormat(f.getValue(v)))
        }
      catch case _: AbsentInformationException => Nil
    val self =
      if method.isStatic || method.isNative then Nil
      else Option(f.thisObject()).map(o => DebugVariable("this", shortType(o.referenceType.name), ValueFormat(o))).toList
    DebugFrame(s"${shortType(loc.declaringType.name)}.${method.name}", loc.lineNumber, self ++ locals)

  // ------------------------------------------------------------------ 画面からの操作

  def command(cmd: DebugCommand): Unit =
    lastUsed = System.currentTimeMillis()
    synchronized {
      try
        updateBreakpoints(cmd.breakpoints.toSet)
        (cmd.action, status) match
          case ("continue", "paused") => resume()
          case ("stepOver", "paused") => step(StepRequest.STEP_OVER)
          case ("stepInto", "paused") => step(StepRequest.STEP_INTO)
          case ("stepOut", "paused")  => step(StepRequest.STEP_OUT)
          case ("pause", "running")   => pauseNow()
          case ("stop", _)            => stop()
          case _                      => () // wait や、その状態ではできない操作
      catch
        case _: VMDisconnectedException => ()
    }
    awaitPauseOrEnd()

  def awaitPauseOrEnd(): Unit = synchronized {
    val deadline = System.currentTimeMillis() + config.waitMillis
    var left     = config.waitMillis
    while (status == "running" || (stopping && status != "terminated")) && left > 0 do
      wait(left)
      left = deadline - System.currentTimeMillis()
  }

  private def resume(): Unit =
    status = "running"
    reason = ""
    frames = Nil
    pausedThread = None
    runningSince = System.currentTimeMillis()
    vm.resume()

  private def step(depth: Int): Unit =
    pausedThread.foreach { t =>
      val erm = vm.eventRequestManager()
      erm.deleteEventRequests(erm.stepRequests())
      val r = erm.createStepRequest(t, StepRequest.STEP_LINE, depth)
      ExcludedPackages.foreach(r.addClassExclusionFilter) // Java の標準ライブラリの中には入らない
      r.addCountFilter(1)
      r.setSuspendPolicy(EventRequest.SUSPEND_ALL)
      r.enable()
      resume()
    }

  /** 動いているプログラムをその場で止める (無限ループの調査など) */
  private def pauseNow(): Unit =
    vm.suspend()
    val threads = vm.allThreads().asScala.toList
    val target = threads.find { t =>
      try t.frames().asScala.exists(f => userClasses(f.location.declaringType.name))
      catch case NonFatal(_) => false
    }.orElse(threads.find(_.name == "main"))
    target match
      case Some(t) => pauseAt(t, "一時停止")
      case None    => vm.resume()

  def stop(): Unit = synchronized {
    if status != "terminated" then
      reason = "停止しました"
      stopping = true
      if process != null then process.kill()
  }

  def checkRunLimit(now: Long): Unit = synchronized {
    if status == "running" && now - runningSince > config.maxRunMillis then
      reason = s"一時停止せずに ${config.maxRunMillis / 1000} 秒以上動き続けたため停止しました (無限ループの可能性があります)"
      stopping = true
      if process != null then process.kill()
  }

  /** プロセスの終了を待って後片付けする */
  private def finish(): Unit =
    if process != null then
      if !process.process.waitFor(3, TimeUnit.SECONDS) then process.kill()
      process.threads.foreach(_.join(1000))
    synchronized {
      exitCode = if process != null && !process.process.isAlive then Some(process.process.exitValue()) else None
      status = "terminated"
      frames = Nil
      pausedThread = None
      notifyAll()
    }
    runner.cleanup(workDir)

  def state: DebugState = synchronized {
    DebugState(
      sessionId = id,
      status = status,
      compile = compileResult,
      line = frames.headOption.map(_.line).getOrElse(-1),
      reason = reason,
      frames = frames,
      stdout = if process == null then "" else process.stdout.text,
      stderr = if process == null then "" else process.stderr.text,
      exitCode = exitCode,
      truncated = process != null && (process.stdout.truncated || process.stderr.truncated)
    )
  }

  private def shortType(name: String): String = ValueFormat.shortType(name)

/** デバッグ中の値を 1 行の文字列にする */
private object ValueFormat:
  private val MaxItems  = 20
  private val MaxString = 200
  private val Boxed = Set(
    "java.lang.Integer", "java.lang.Long", "java.lang.Short", "java.lang.Byte",
    "java.lang.Double", "java.lang.Float", "java.lang.Boolean", "java.lang.Character"
  )

  def apply(v: Value): String =
    try format(v, 0)
    catch case NonFatal(e) => s"(取得できません: ${e.getClass.getSimpleName})"

  def shortType(name: String): String =
    name.replaceAll("""\bjava\.(lang|util|io|time)\.""", "")

  private def format(v: Value, depth: Int): String = v match
    case null                  => "null"
    case s: StringReference    => quote(s.value)
    case c: CharValue          => s"'${escape(c.value.toString)}'"
    case p: PrimitiveValue     => p.toString
    case a: ArrayReference     => array(a, depth)
    case o: ObjectReference    => obj(o, depth)
    case other                 => other.toString

  private def array(a: ArrayReference, depth: Int): String =
    val n = a.length
    if depth >= 2 then s"${shortType(a.referenceType.name).stripSuffix("[]")}[$n]"
    else if n == 0 then "[]"
    else
      val items = a.getValues(0, n.min(MaxItems)).asScala.map(format(_, depth + 1))
      items.mkString("[", ", ", if n > MaxItems then s", … (全 $n 個)]" else "]")

  private def obj(o: ObjectReference, depth: Int): String =
    val rt   = o.referenceType
    val name = rt.name
    def field(f: String): Option[Value] = Option(rt.fieldByName(f)).map(o.getValue)
    if Boxed(name) then field("value").map(format(_, depth)).getOrElse(name)
    else if isEnum(rt) then field("name").map {
      case s: StringReference => s.value
      case v                  => format(v, depth)
    }.getOrElse(shortType(name))
    else if name == "java.util.ArrayList" then
      val size = field("size").collect { case i: IntegerValue => i.value }.getOrElse(0)
      field("elementData") match
        case Some(arr: ArrayReference) if depth < 2 =>
          val items = arr.getValues(0, size.min(MaxItems).min(arr.length)).asScala.map(format(_, depth + 1))
          items.mkString("[", ", ", if size > MaxItems then s", … (全 $size 個)]" else "]")
        case _ => s"ArrayList(size=$size)"
    else if name.startsWith("java.") || name.startsWith("jdk.") || name.startsWith("sun.") then shortType(name)
    else if depth >= 1 then s"${shortType(name)}{…}"
    else
      val fields = rt.allFields().asScala.toList.filter(f => !f.isStatic && !f.isSynthetic).take(10)
      fields.map(f => s"${f.name}=${format(o.getValue(f), depth + 1)}").mkString(s"${shortType(name)}{", ", ", "}")

  private def isEnum(rt: ReferenceType): Boolean = rt match
    case c: ClassType => Option(c.superclass).exists(_.name == "java.lang.Enum")
    case _            => false

  private def quote(s: String): String =
    val cut = if s.length > MaxString then s.take(MaxString) + "…" else s
    "\"" + escape(cut) + "\""

  private def escape(s: String): String =
    s.flatMap {
      case '\n' => "\\n"
      case '\t' => "\\t"
      case '\r' => "\\r"
      case '"'  => "\\\""
      case '\\' => "\\\\"
      case c    => c.toString
    }
