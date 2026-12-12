package javabrowser.client

import com.raquo.laminar.api.L.*

/** 問題文用の小さな Markdown 変換。
  *
  * 対応: 見出し (#〜###)、段落、```コードブロック```、箇条書き (- / 1.)、表 (| a | b |)、
  * 引用 (>)、インラインの `code` と **強調**。HTML 文字列を経由せず DOM ノードを直接組み立てる。
  */
object Markdown:
  def render(source: String): HtmlElement =
    div(cls := "markdown", blocks(source.replace("\r\n", "\n").split("\n", -1).toList))

  private val Heading = """(#{1,4})\s+(.*)""".r
  private val Bullet  = """\s*[-*]\s+(.*)""".r
  private val Ordered = """\s*\d+\.\s+(.*)""".r

  private def blocks(lines: List[String]): List[HtmlElement] =
    lines match
      case Nil => Nil
      case line :: rest if line.trim.isEmpty => blocks(rest)
      case line :: rest if line.trim.startsWith("```") =>
        val lang          = line.trim.drop(3).trim
        val (code, after) = rest.span(l => !l.trim.startsWith("```"))
        pre(cls := "code-block", dataAttr("lang") := lang, code.mkString("\n")) :: blocks(after.drop(1))
      case Heading(marks, text) :: rest =>
        val el = marks.length match
          case 1 => h2(inlines(text))
          case 2 => h3(inlines(text))
          case _ => h4(inlines(text))
        el :: blocks(rest)
      case (line @ Bullet(_)) :: _ =>
        val (items, after) = lines.span { case Bullet(_) => true; case _ => false }
        ul(items.collect { case Bullet(t) => li(inlines(t)) }) :: blocks(after)
      case (line @ Ordered(_)) :: _ =>
        val (items, after) = lines.span { case Ordered(_) => true; case _ => false }
        ol(items.collect { case Ordered(t) => li(inlines(t)) }) :: blocks(after)
      case line :: _ if line.trim.startsWith("|") =>
        val (rows, after) = lines.span(_.trim.startsWith("|"))
        table(rows) :: blocks(after)
      case line :: _ if line.trim.startsWith(">") =>
        val (quoted, after) = lines.span(_.trim.startsWith(">"))
        blockQuote(blocks(quoted.map(_.trim.drop(1)))) :: blocks(after)
      case _ =>
        val (para, after) = lines.span(l => l.trim.nonEmpty && !isBlockStart(l))
        val (body, rest)  = if para.isEmpty then (lines.take(1), lines.drop(1)) else (para, after)
        p(body.zipWithIndex.flatMap { (l, i) => (if i > 0 then List(br()) else Nil) ++ inlines(l) }) :: blocks(rest)

  private def isBlockStart(l: String): Boolean =
    val t = l.trim
    t.startsWith("```") || t.startsWith("#") || t.startsWith("|") || t.startsWith(">") ||
    Bullet.matches(l) || Ordered.matches(l)

  private def table(rows: List[String]): HtmlElement =
    def cells(r: String) = r.trim.stripPrefix("|").stripSuffix("|").split("\\|", -1).map(_.trim).toList
    val isSep = (r: String) => r.matches("""\s*\|[\s:|-]+\|?\s*""")
    val (head, body) = rows match
      case h :: sep :: b if isSep(sep) => (Some(h), b)
      case b                           => (None, b)
    com.raquo.laminar.api.L.table(
      head.map(h => thead(tr(cells(h).map(c => th(inlines(c)))))),
      tbody(body.map(r => tr(cells(r).map(c => td(inlines(c))))))
    )

  /** インライン要素: `code` と **強調** */
  private def inlines(text: String): List[Modifier[HtmlElement]] =
    val out = List.newBuilder[Modifier[HtmlElement]]
    val sb  = new StringBuilder
    def flush(): Unit = if sb.nonEmpty then { out += sb.toString; sb.clear() }
    var i = 0
    while i < text.length do
      if text.charAt(i) == '`' && text.indexOf('`', i + 1) > i then
        val end = text.indexOf('`', i + 1)
        flush(); out += code(text.substring(i + 1, end)); i = end + 1
      else if text.startsWith("**", i) && text.indexOf("**", i + 2) > i then
        val end = text.indexOf("**", i + 2)
        flush(); out += strong(text.substring(i + 2, end)); i = end + 2
      else
        sb.append(text.charAt(i)); i += 1
    flush()
    out.result()
