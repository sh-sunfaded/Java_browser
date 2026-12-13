package javabrowser.client

/** Java ソースを色分け用の HTML に変換する (エディタの背面に重ねる表示専用)。
  *
  * 字句は大まかに分類するだけで、構文解析はしない。入力途中の不完全なコード
  * (閉じていない文字列やコメント) でも例外を出さずに最後まで色を付ける。
  */
object JavaHighlight:
  private val Keywords = Set(
    "abstract", "assert", "break", "case", "catch", "class", "const", "continue", "default", "do", "else", "enum",
    "extends", "final", "finally", "for", "goto", "if", "implements", "import", "instanceof", "interface", "native",
    "new", "package", "private", "protected", "public", "return", "static", "strictfp", "super", "switch",
    "synchronized", "this", "throw", "throws", "transient", "try", "volatile", "while", "var", "record", "yield",
    "sealed", "permits", "non-sealed"
  )
  private val PrimitiveTypes = Set("boolean", "byte", "char", "short", "int", "long", "float", "double", "void")
  private val Literals       = Set("true", "false", "null")

  /** 色分けした HTML。末尾が改行のときも最終行の高さが textarea と揃うよう空白を足す */
  def toHtml(src: String): String =
    val sb = new StringBuilder(src.length * 2)
    tokenize(src, (kind, text) => append(sb, kind, text))
    sb.append(' ')
    sb.toString

  private def append(sb: StringBuilder, kind: String, text: String): Unit =
    if kind.isEmpty then escape(sb, text)
    else
      sb.append("<span class=\"tk-").append(kind).append("\">")
      escape(sb, text)
      sb.append("</span>")

  private def escape(sb: StringBuilder, s: String): Unit =
    s.foreach {
      case '<' => sb.append("&lt;")
      case '>' => sb.append("&gt;")
      case '&' => sb.append("&amp;")
      case c   => sb.append(c)
    }

  /** 字句ごとに (種類, 文字列) を渡す。種類 "" は色を付けない部分 */
  def tokenize(src: String, emit: (String, String) => Unit): Unit =
    val n = src.length
    var i = 0
    def at(k: Int): Char = if k < n then src.charAt(k) else '\u0000'
    def indexOrEnd(s: String, from: Int): Int =
      val k = src.indexOf(s, from)
      if k < 0 then n else k + s.length

    while i < n do
      val c     = src.charAt(i)
      val start = i
      if c == '/' && at(i + 1) == '/' then
        i = src.indexOf('\n', i) match
          case -1 => n
          case k  => k
        emit("comment", src.substring(start, i))
      else if c == '/' && at(i + 1) == '*' then
        i = indexOrEnd("*/", i + 2)
        emit("comment", src.substring(start, i))
      else if c == '"' && at(i + 1) == '"' && at(i + 2) == '"' then
        i = indexOrEnd("\"\"\"", i + 3) // テキストブロック
        emit("string", src.substring(start, i))
      else if c == '"' || c == '\'' then
        i += 1
        while i < n && src.charAt(i) != c && src.charAt(i) != '\n' do
          i += (if src.charAt(i) == '\\' then 2 else 1)
        if i < n && src.charAt(i) == c then i += 1
        i = i.min(n)
        emit("string", src.substring(start, i))
      else if c == '@' && Character.isJavaIdentifierStart(at(i + 1)) then
        i += 1
        while i < n && Character.isJavaIdentifierPart(src.charAt(i)) do i += 1
        emit("annotation", src.substring(start, i))
      else if c.isDigit || (c == '.' && at(i + 1).isDigit) then
        i += 1
        while i < n && (src.charAt(i).isLetterOrDigit || src.charAt(i) == '_' || src.charAt(i) == '.') do i += 1
        emit("number", src.substring(start, i))
      else if Character.isJavaIdentifierStart(c) then
        i += 1
        while i < n && Character.isJavaIdentifierPart(src.charAt(i)) do i += 1
        val word = src.substring(start, i)
        var j    = i
        while j < n && (src.charAt(j) == ' ' || src.charAt(j) == '\t') do j += 1
        val kind =
          if Keywords(word) then "keyword"
          else if PrimitiveTypes(word) then "type"
          else if Literals(word) then "literal"
          else if at(j) == '(' then "method"
          else if word.head.isUpper then "type"
          else ""
        emit(kind, word)
      else
        // 色を付けない文字はまとめて渡す
        i += 1
        while i < n && !isTokenStart(src, i) do i += 1
        emit("", src.substring(start, i))

  private def isTokenStart(src: String, i: Int): Boolean =
    val c    = src.charAt(i)
    val next = if i + 1 < src.length then src.charAt(i + 1) else '\u0000'
    Character.isJavaIdentifierStart(c) || c.isDigit || c == '"' || c == '\'' || c == '@' ||
    (c == '/' && (next == '/' || next == '*')) || (c == '.' && next.isDigit)
