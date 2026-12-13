package javabrowser.server

import javabrowser.shared.*

class DebuggerSuite extends munit.FunSuite:
  override val munitTimeout = scala.concurrent.duration.Duration(120, "s")

  private val runner   = new JavaRunner()
  private val debugger = new Debugger(runner, DebuggerConfig(waitMillis = 10_000))

  private val program =
    """import java.util.*;
      |
      |public class Main {
      |    static int square(int x) {
      |        int y = x * x;
      |        return y;
      |    }
      |
      |    public static void main(String[] args) {
      |        Scanner sc = new Scanner(System.in);
      |        int n = sc.nextInt();
      |        List<String> names = new ArrayList<>();
      |        names.add("a");
      |        int[] arr = {1, 2, 3};
      |        int s = square(n);
      |        System.out.println("square=" + s);
      |    }
      |}
      |""".stripMargin

  /** 終了するまで続行する */
  private def runToEnd(state: DebugState, bps: List[Int] = Nil): DebugState =
    var s = state
    var n = 0
    while s.status != "terminated" && n < 20 do
      s = debugger.command(s.sessionId, DebugCommand(if s.status == "paused" then "continue" else "wait", bps)).get
      n += 1
    s

  private def vars(s: DebugState): Map[String, String] =
    s.frames.head.variables.map(v => v.name -> v.value).toMap

  test("ブレークポイントで止まり、変数とステップ実行が見える") {
    val s1 = debugger.start(DebugStartRequest(program, "7\n", Nil, List(15)))
    assertEquals(s1.status, "paused", s1.toString)
    assertEquals(s1.line, 15)
    assertEquals(s1.frames.head.method, "Main.main")
    val v = vars(s1)
    assertEquals(v("n"), "7")
    assertEquals(v("names"), "[\"a\"]")
    assertEquals(v("arr"), "[1, 2, 3]")

    // ステップイン → square の中へ
    val s2 = debugger.command(s1.sessionId, DebugCommand("stepInto", List(15))).get
    assertEquals(s2.status, "paused")
    assertEquals(s2.frames.head.method, "Main.square")
    assertEquals(s2.line, 5)
    assertEquals(s2.frames.map(_.method), List("Main.square", "Main.main"))

    // ステップオーバー → 6 行目、y が見える
    val s3 = debugger.command(s1.sessionId, DebugCommand("stepOver", List(15))).get
    assertEquals(s3.line, 6)
    assertEquals(vars(s3)("y"), "49")

    // ステップアウト → main に戻る
    val s4 = debugger.command(s1.sessionId, DebugCommand("stepOut", List(15))).get
    assertEquals(s4.frames.head.method, "Main.main")

    val end = runToEnd(s4, List(15))
    assertEquals(end.status, "terminated")
    assertEquals(end.stdout.trim, "square=49")
    assertEquals(end.exitCode, Some(0))
  }

  test("ブレークポイントがなければ main の先頭で止まる") {
    val s = debugger.start(DebugStartRequest(program, "3\n", Nil, Nil))
    assertEquals(s.status, "paused")
    assertEquals(s.line, 10)
    val end = runToEnd(s)
    assertEquals(end.stdout.trim, "square=9")
  }

  test("ステップ実行で標準ライブラリの中には入らない") {
    val s1 = debugger.start(DebugStartRequest(program, "2\n", Nil, List(13)))
    val s2 = debugger.command(s1.sessionId, DebugCommand("stepInto", List(13))).get
    assertEquals(s2.status, "paused")
    assertEquals(s2.frames.head.method, "Main.main")
    assertEquals(s2.line, 14)
    debugger.command(s1.sessionId, DebugCommand("stop", Nil))
  }

  test("捕捉されない例外の発生地点で止まる") {
    val code =
      """public class Main {
        |    public static void main(String[] args) {
        |        int[] a = new int[2];
        |        for (int i = 0; i <= 2; i++) {
        |            a[i] = i;
        |        }
        |    }
        |}
        |""".stripMargin
    val s = debugger.start(DebugStartRequest(code, "", Nil, List(100)))
    assertEquals(s.status, "paused", s.toString)
    assertEquals(s.line, 5)
    assert(s.reason.contains("ArrayIndexOutOfBoundsException"), s.reason)
    assertEquals(vars(s)("i"), "2")
    val end = runToEnd(s, List(100))
    assert(end.stderr.contains("ArrayIndexOutOfBoundsException"))
    assertEquals(end.exitCode, Some(1))
  }

  test("無限ループを一時停止して、停止できる") {
    val code =
      """public class Main {
        |    public static void main(String[] args) {
        |        long count = 0;
        |        while (true) {
        |            count++;
        |        }
        |    }
        |}
        |""".stripMargin
    val quick = new Debugger(runner, DebuggerConfig(waitMillis = 1000))
    val s1    = quick.start(DebugStartRequest(code, "", Nil, List(100)))
    assertEquals(s1.status, "running")
    val s2 = quick.command(s1.sessionId, DebugCommand("pause", List(100))).get
    assertEquals(s2.status, "paused")
    assert(Set(4, 5)(s2.line), s2.toString)
    assert(vars(s2)("count").toLong > 0)
    val s3 = quick.command(s1.sessionId, DebugCommand("stop", Nil)).get
    assertEquals(s3.status, "terminated")
  }

  test("オブジェクトのフィールドを表示する") {
    val code =
      """class Wallet {
        |    private int balance = 100;
        |    private String owner = "太郎";
        |    void pay(int x) {
        |        balance -= x;
        |    }
        |}
        |public class Main {
        |    public static void main(String[] args) {
        |        Wallet w = new Wallet();
        |        w.pay(30);
        |    }
        |}
        |""".stripMargin
    val s = debugger.start(DebugStartRequest(code, "", Nil, List(5)))
    assertEquals(s.frames.head.method, "Wallet.pay")
    assertEquals(vars(s)("this"), "Wallet{balance=100, owner=\"太郎\"}")
    assertEquals(vars(s)("x"), "30")
    assertEquals(s.frames(1).variables.find(_.name == "w").map(_.value), Some("Wallet{balance=100, owner=\"太郎\"}"))
    runToEnd(s, List(5))
  }

  test("コンパイルエラーなら起動しない") {
    val s = debugger.start(DebugStartRequest("public class Main { void f( }", "", Nil, Nil))
    assertEquals(s.status, "compileError")
    assert(!s.compile.success)
  }

  test("エラー検査は文字位置を返す") {
    val code = "public class Main {\n    int x = \"a\";\n}\n"
    val r    = runner.check(code)
    assert(!r.success)
    val d = r.diagnostics.head
    assertEquals(d.line, 2L)
    assertEquals(code.substring(d.start.toInt, d.end.toInt), "\"a\"")
  }
