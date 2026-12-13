package javabrowser.server

import java.nio.file.Path
import javabrowser.shared.*

class InspectorSuite extends munit.FunSuite:
  private val runner = new JavaRunner()

  private def inspections(code: String): List[Diagnostic] =
    runner.check(code).diagnostics.filter(_.kind == "inspection")

  private def wrap(body: String): String =
    s"""public class Main {
       |    public static void main(String[] args) {
       |$body
       |    }
       |}
       |""".stripMargin

  private def marked(code: String, d: Diagnostic): String = code.substring(d.start.toInt, d.end.toInt)

  test("文字列の == 比較") {
    val code = wrap("        String a = args[0];\n        if (a == \"x\") System.out.println(a);")
    val ds   = inspections(code)
    assertEquals(ds.map(_.line), List(4L))
    assertEquals(marked(code, ds.head), "a == \"x\"")
    assert(ds.head.message.contains("equals"))
  }

  test("null との比較は指摘しない") {
    assertEquals(inspections(wrap("        String a = args[0];\n        if (a == null) System.out.println(a);")), Nil)
  }

  test("整数同士の割り算を double に代入") {
    val code = wrap("        int a = 7, b = 2;\n        double d = a / b;\n        double e = (double) a / b;\n        System.out.println(d + e);")
    val ds   = inspections(code)
    assertEquals(ds.map(_.line), List(4L))
    assertEquals(marked(code, ds.head), "a / b")
  }

  test("空の catch と true との比較") {
    val code = wrap(
      "        boolean f = args.length > 0;\n        if (f == true) System.out.println(1);\n        try { Integer.parseInt(\"x\"); } catch (NumberFormatException e) { }"
    )
    assertEquals(inspections(code).map(_.line), List(4L, 5L))
  }

  test("使われていない変数") {
    val code = wrap("        int unused = 1;\n        int used = 2;\n        for (String s : args) System.out.println(used);")
    val ds   = inspections(code)
    assertEquals(ds.map(_.message.takeWhile(_ != 'は')), List("変数 unused "))
  }

  test("javac の lint 警告 (switch の fall-through)") {
    val code = wrap("        switch (args.length) {\n            case 0: System.out.println(0);\n            case 1: System.out.println(1); break;\n        }")
    val r    = runner.check(code)
    assert(r.success)
    assertEquals(r.diagnostics.filter(_.kind == "warning").map(_.line), List(5L))
  }

  test("エラーがあるときはエラーだけ") {
    val r = runner.check(wrap("        int x = \"a\";\n        String s = args[0]; if (s == \"b\") {}"))
    assert(!r.success)
    assertEquals(r.diagnostics.map(_.kind).distinct, List("error"))
  }

  test("模範解答には指摘が出ない") {
    val repo = ProblemRepository.load(Path.of("problems"))
    val found = repo.problems.flatMap { p =>
      runner.check(p.answerCode).diagnostics.filter(_.kind != "note").map(d => s"${p.id}:${d.line} [${d.kind}] ${d.message}")
    }
    assertEquals(found, Nil, found.mkString("\n"))
  }
