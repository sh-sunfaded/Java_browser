package javabrowser.server

import java.nio.file.Path
import javabrowser.shared.*

/** 問題集の整合性チェック: すべての模範解答が全テストに合格し、初期コードがコンパイルできること */
class ProblemsSuite extends munit.FunSuite:
  override val munitTimeout = scala.concurrent.duration.Duration(20, "min")

  private val repo   = ProblemRepository.load(Path.of("problems"))
  private val grader = new Grader(new JavaRunner(RunnerConfig(timeoutMillis = 15000)))

  test("問題が読み込める") {
    assert(repo.problems.nonEmpty)
    assertEquals(repo.problems.map(_.id).distinct.size, repo.problems.size)
    repo.problems.foreach(p => assert(p.tests.nonEmpty, s"${p.id} にテストケースがありません"))
  }

  for p <- repo.problems do
    test(s"${p.id} 模範解答が全テストに合格する") {
      val res = grader.submit(p, p.answerCode)
      assert(res.compile.success, s"コンパイルエラー: ${res.compile.diagnostics}")
      res.cases.filterNot(_.passed).foreach { c =>
        fail(s"ケース ${c.test.name} 不合格\n期待:\n${c.test.expected}\n実際:\n${c.execution.stdout}\n${c.execution.stderr}")
      }
    }

    test(s"${p.id} 初期コードがコンパイルできる") {
      val res = grader.run(RunRequest(p.starterCode, p.tests.head.stdin, p.tests.head.args))
      assert(res.compile.success, s"コンパイルエラー: ${res.compile.diagnostics}")
    }

class RunnerSuite extends munit.FunSuite:
  private val runner = new JavaRunner(RunnerConfig(timeoutMillis = 3000))
  private val grader = new Grader(runner)

  test("標準入力と引数を受け取って実行できる") {
    val code =
      """import java.util.Scanner;
        |public class Main {
        |  public static void main(String[] args) {
        |    Scanner sc = new Scanner(System.in);
        |    System.out.println("こんにちは " + sc.nextLine() + " " + args.length);
        |  }
        |}""".stripMargin
    val res = grader.run(RunRequest(code, "世界\n", List("a", "b")))
    assert(res.compile.success)
    assertEquals(res.execution.map(_.stdout.trim), Some("こんにちは 世界 2"))
  }

  test("コンパイルエラーは行番号付きで返る") {
    val res = grader.run(RunRequest("public class Main {\n  int x = \"a\";\n}", "", Nil))
    assert(!res.compile.success)
    assertEquals(res.compile.diagnostics.head.line, 2L)
  }

  test("無限ループは時間切れになる") {
    val res = grader.run(RunRequest("public class Main { public static void main(String[] a) { while (true) {} } }", "", Nil))
    assert(res.execution.exists(_.timedOut))
  }

  test("package 宣言があっても実行できる") {
    val res = grader.run(RunRequest("package app;\npublic class Main { public static void main(String[] a) { System.out.println(1); } }", "", Nil))
    assertEquals(res.execution.map(_.stdout.trim), Some("1"))
  }

  test("出力の比較は行末の空白と末尾の改行を無視する") {
    assert(OutputCompare.matches("a\nb\n", "a  \r\nb"))
    assert(!OutputCompare.matches("a b", "ab"))
  }
