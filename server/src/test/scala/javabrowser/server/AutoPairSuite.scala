package javabrowser.server

import javabrowser.shared.AutoPair

/** `|` をカーソル位置 (`[...]` を選択範囲) として、入力後のテキストを比べる */
class AutoPairSuite extends munit.FunSuite:
  private def parse(s: String): (String, Int, Int) =
    if s.contains("[") then
      val a = s.indexOf('['); val b = s.indexOf(']') - 1
      (s.replace("[", "").replace("]", ""), a, b)
    else
      val a = s.indexOf('|')
      (s.replace("|", ""), a, a)

  private def show(text: String, e: AutoPair.Edit): String =
    val t = text.substring(0, e.from) + e.insert + text.substring(e.to)
    if e.selStart == e.selEnd then t.substring(0, e.selStart) + "|" + t.substring(e.selStart)
    else t.substring(0, e.selStart) + "[" + t.substring(e.selStart, e.selEnd) + "]" + t.substring(e.selEnd)

  private def typed(before: String, ch: Char): String =
    val (t, s, e) = parse(before)
    AutoPair.typed(t, s, e, ch).map(show(t, _)).getOrElse(t.substring(0, s) + ch + "|" + t.substring(e))

  private def bs(before: String): String =
    val (t, s, e) = parse(before)
    AutoPair.backspace(t, s, e).map(show(t, _)).getOrElse(t.substring(0, s - 1) + "|" + t.substring(e))

  private def enter(before: String): String =
    val (t, s, e) = parse(before)
    show(t, AutoPair.enter(t, s, e))

  test("開き括弧で閉じ括弧も入る") {
    assertEquals(typed("System.out.println|", '('), "System.out.println(|)")
    assertEquals(typed("a = new int|;", '['), "a = new int[|];")
    assertEquals(typed("if (x) |", '{'), "if (x) {|}")
  }

  test("閉じ括弧は打ち越す") {
    assertEquals(typed("f(|)", ')'), "f()|")
    assertEquals(typed("f(g(|))", ')'), "f(g()|)")
    assertEquals(typed("f(|", ')'), "f()|")
  }

  test("引用符の補完と打ち越し") {
    assertEquals(typed("println(|)", '"'), "println(\"|\")")
    assertEquals(typed("println(\"abc|\")", '"'), "println(\"abc\"|)")
    assertEquals(typed("char c = |;", '\''), "char c = '|';")
    assertEquals(typed("char c = 'a|';", '\''), "char c = 'a'|;")
  }

  test("文字列・コメントの中や識別子の前では補完しない") {
    assertEquals(typed("s = \"(|\"", '('), "s = \"((|\"")
    assertEquals(typed("// see |", '('), "// see (|")
    assertEquals(typed("/* a |", '"'), "/* a \"|")
    assertEquals(typed("f|x", '('), "f(|x")
    assertEquals(typed("s = \"it|\"", '\''), "s = \"it'|\"")
    assertEquals(typed("s = \"a\\|\"", '"'), "s = \"a\\\"|\"")
  }

  test("選択範囲を囲む") {
    assertEquals(typed("x = [a + b];", '('), "x = ([a + b]);")
    assertEquals(typed("println([hello]);", '"'), "println(\"[hello]\");")
  }

  test("空の組の Backspace は両方消す") {
    assertEquals(bs("f(|)"), "f|")
    assertEquals(bs("s = \"|\""), "s = |")
    assertEquals(bs("f(a|)"), "f(|)")
  }

  test("{} の間の Enter でブロックを開く") {
    assertEquals(enter("    if (x) {|}"), "    if (x) {\n        |\n    }")
    assertEquals(enter("    int a = 1;|"), "    int a = 1;\n    |")
    assertEquals(enter("class A {|"), "class A {\n    |")
  }
