package javabrowser.shared

/** エディタの軽い入力補完 (括弧・引用符の自動補完)。
  *
  * 画面に依存しない純粋な関数にしてあり、エディタは返された [[AutoPair.Edit]] を適用するだけ。
  *
  *   - `(` `[` `{` `"` `'` を打つと閉じ側も入れ、カーソルを間に置く
  *   - すぐ右にある閉じ側と同じ文字を打つと、入力せずに右へ進む (二重に入らない)
  *   - 空の組の間で Backspace を押すと、両方を消す
  *   - 選択中に開き側を打つと、選択範囲を囲む
  *   - `{}` の間で Enter を押すと、字下げしたブロックにする
  *
  * 文字列・コメントの中、識別子の直前、エスケープ (`\"`) では補完しない。
  */
object AutoPair:
  /** text の [from, to) を insert に置き換え、選択範囲を [selStart, selEnd) にする */
  final case class Edit(from: Int, to: Int, insert: String, selStart: Int, selEnd: Int)

  val Indent = "    "

  private val Pairs   = Map('(' -> ')', '[' -> ']', '{' -> '}', '"' -> '"', '\'' -> '\'')
  private val Closers = Set(')', ']', '}')

  private def isWord(c: Char): Boolean = c.isLetterOrDigit || c == '_' || c == '$'

  /** 文字 ch を打ったとき。None なら普通に入力させる */
  def typed(text: String, start: Int, end: Int, ch: Char): Option[Edit] =
    val next = if end < text.length then Some(text.charAt(end)) else None
    val prev = if start > 0 then Some(text.charAt(start - 1)) else None
    val ctx  = context(text, start)

    if start != end then
      // 選択範囲を囲む (コメントの中でも、明示的な操作なので行う)
      Pairs.get(ch).map { close =>
        val sel = text.substring(start, end)
        Edit(start, end, s"$ch$sel$close", start + 1, end + 1)
      }
    else if (Closers(ch) || ch == '"' || ch == '\'') && next.contains(ch) && !ctx.inComment &&
      !prev.contains('\\') &&
      (ch != '"' || ctx.inString) && (ch != '\'' || ctx.inChar)
    then Some(Edit(start, start, "", start + 1, start + 1)) // 閉じ側を打ち越す
    else if ctx.inString || ctx.inChar || ctx.inComment then None
    else
      Pairs.get(ch).flatMap { close =>
        val beforeWordOrQuote = next.exists(c => isWord(c) || c == '"' || c == '\'')
        val quote             = ch == '"' || ch == '\''
        val afterWord         = prev.exists(c => isWord(c) || c == '\\')
        if beforeWordOrQuote || (quote && afterWord) then None
        else Some(Edit(start, start, s"$ch$close", start + 1, start + 1))
      }

  /** Backspace を押したとき */
  def backspace(text: String, start: Int, end: Int): Option[Edit] =
    if start != end || start == 0 || start >= text.length then None
    else
      val prev = text.charAt(start - 1)
      val next = text.charAt(start)
      Pairs.get(prev).filter(_ == next).map(_ => Edit(start - 1, start + 1, "", start - 1, start - 1))

  /** Enter を押したとき: 前の行の字下げを引き継ぎ、`{` の後はさらに 1 段下げる */
  def enter(text: String, start: Int, end: Int): Edit =
    val lineStart = text.lastIndexOf('\n', start - 1) + 1
    val before    = text.substring(lineStart, start)
    val base      = before.takeWhile(c => c == ' ' || c == '\t')
    val opens     = before.trim.endsWith("{")
    val rest      = text.substring(end)
    val closes    = rest.dropWhile(_ == ' ').startsWith("}")
    if opens && closes then
      // {|} → {\n    |\n}
      val afterSpaces = rest.takeWhile(_ == ' ').length
      val inserted    = "\n" + base + Indent + "\n" + base
      val caret       = start + 1 + base.length + Indent.length
      Edit(start, end + afterSpaces, inserted, caret, caret)
    else
      val inserted = "\n" + base + (if opens then Indent else "")
      Edit(start, end, inserted, start + inserted.length, start + inserted.length)

  /** カーソル位置が文字列・文字リテラル・コメントの中か */
  final case class Context(inString: Boolean, inChar: Boolean, inComment: Boolean)

  def context(text: String, pos: Int): Context =
    // ブロックコメントの中か (位置より前で、最後の /* が */ で閉じていない)
    val head    = text.substring(0, pos)
    val inBlock = head.lastIndexOf("/*") > head.lastIndexOf("*/") && !lineCommentBefore(head, head.lastIndexOf("/*"))
    val lineStart = head.lastIndexOf('\n') + 1
    var inString  = false
    var inChar    = false
    var inLine    = false
    var i         = lineStart
    while i < pos && !inLine do
      val c = text.charAt(i)
      if inString || inChar then
        if c == '\\' then i += 1
        else if inString && c == '"' then inString = false
        else if inChar && c == '\'' then inChar = false
      else if c == '"' then inString = true
      else if c == '\'' then inChar = true
      else if c == '/' && i + 1 < pos && text.charAt(i + 1) == '/' then inLine = true
      i += 1
    Context(inString, inChar, inBlock || inLine)

  // その位置のブロックコメント開始が、同じ行の行コメントの中にあるか (おおまかな判定)
  private def lineCommentBefore(head: String, at: Int): Boolean =
    if at < 0 then false
    else
      val ls = head.lastIndexOf('\n', at) + 1
      head.substring(ls, at).contains("//")
