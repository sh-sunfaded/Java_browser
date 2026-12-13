package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom

/** 行番号付きのコードエディタ (textarea ベース、Java の色分け表示付き)。
  *
  *   - Tab / Shift+Tab: 字下げ・字下げ解除 (選択範囲の複数行にも対応)
  *   - Enter: 前の行の字下げを引き継ぐ (`{` の後はさらに 4 文字)
  *   - `}`: 空白だけの行なら字下げを 1 段戻す
  *   - Ctrl(⌘)+Enter: 実行 / Ctrl(⌘)+Shift+Enter: 提出
  */
/** エディタに重ねて表示する印 */
final case class EditorMarks(
    errors: List[EditorMarks.Range] = Nil, // 入力中のエラー検査で見つかった箇所 (波線)
    breakpoints: Set[Int] = Set.empty,     // ブレークポイントの行
    currentLine: Option[Int] = None        // デバッグで一時停止している行
)
object EditorMarks:
  final case class Range(start: Int, end: Int, line: Int, message: String, warning: Boolean)

object CodeEditor:
  private val Indent = "    "

  def apply(
      code: Var[String],
      errorLines: Signal[Set[Long]],
      jumpTo: EventStream[Long],
      onRun: () => Unit,
      onSubmit: () => Unit,
      marks: Signal[EditorMarks] = Val(EditorMarks()),
      onToggleBreakpoint: Int => Unit = _ => (),
      reveal: EventStream[Int] = EventStream.empty
  ): HtmlElement =
    val lineCount = code.signal.map(c => c.count(_ == '\n') + 1).distinct

    val gutterEl = div(
      cls := "gutter",
      title := "行番号をクリックすると、ブレークポイント (デバッグで止める行) を付け外しできます",
      children <-- lineCount.combineWith(errorLines, marks).map { (count, errs, m) =>
        val messages = m.errors.groupBy(_.line).view.mapValues(_.map(_.message).mkString("\n")).toMap
        (1 to count).toList.map { i =>
          div(
            cls := "ln",
            cls("ln-error") := errs.contains(i.toLong) || m.errors.exists(r => r.line == i && !r.warning),
            cls("ln-bp") := m.breakpoints.contains(i),
            cls("ln-current") := m.currentLine.contains(i),
            messages.get(i).map(msg => title := msg),
            onClick --> { _ => onToggleBreakpoint(i) },
            i.toString
          )
        }
      }
    )

    // 行全体の帯 (一時停止中の行・ブレークポイントの行)
    val bandsInner = div(
      cls := "line-bands-inner",
      height <-- lineCount.map(n => s"calc(${n} * var(--lh) + 20px)"),
      children <-- marks.map { m =>
        val bp  = m.breakpoints.toList.sorted.map(l => band(l, "band-bp"))
        val cur = m.currentLine.toList.map(l => band(l, "band-current"))
        bp ++ cur
      }
    )
    val bandsEl = div(cls := "line-bands", aria.hidden := true, bandsInner)

    // エラー箇所の波線 (文字は透明で、下線だけ見える)
    val underlineEl = pre(
      cls := "code-underline",
      aria.hidden := true,
      inContext { el =>
        code.signal.combineWith(marks.map(_.errors)) --> { (c, errs) => el.ref.innerHTML = underlineHtml(c, errs) }
      }
    )

    // 色分け表示: 文字色を透明にした textarea の背面に、同じ位置で色付きの <pre> を重ねる
    val highlightEl = pre(
      cls := "code-highlight",
      aria.hidden := true,
      inContext { el => code.signal --> { c => el.ref.innerHTML = JavaHighlight.toHtml(c) } }
    )

    val area = textArea(
      cls := "code-input",
      spellCheck := false,
      autoComplete := "off",
      dataAttr("gramm") := "false",
      controlled(value <-- code.signal, onInput.mapToValue --> code),
      onScroll --> { e =>
        val t = e.target.asInstanceOf[dom.HTMLElement]
        gutterEl.ref.scrollTop = t.scrollTop
        List(highlightEl.ref, underlineEl.ref, bandsEl.ref).foreach { layer =>
          layer.scrollTop = t.scrollTop
          layer.scrollLeft = t.scrollLeft
        }
      },
      inContext { el =>
        List(
          onKeyDown --> { e => handleKey(el.ref, e, onRun, onSubmit) },
          jumpTo --> { line => goToLine(el.ref, line) },
          reveal --> { line => revealLine(el.ref, line) }
        )
      }
    )

    div(cls := "editor", gutterEl, div(cls := "code-area", bandsEl, underlineEl, highlightEl, area))

  private def band(line: Int, kind: String): HtmlElement =
    div(cls := s"band $kind", top := s"calc(10px + ${line - 1} * var(--lh))")

  /** エラー範囲を波線の span で囲んだ HTML (文字そのものは CSS で透明にする) */
  private def underlineHtml(src: String, errors: List[EditorMarks.Range]): String =
    val n = src.length
    // 範囲が空のとき (例: 「; がありません」) は前の 1 文字に付ける
    val ranges = errors.flatMap { r =>
      val s0 = r.start.max(0).min(n)
      val e0 = r.end.max(s0).min(n)
      val (s, e) =
        if e0 > s0 && !src.substring(s0, e0).forall(_ == '\n') then (s0, e0)
        else if s0 < n && src.charAt(s0) != '\n' then (s0, s0 + 1)
        else if s0 > 0 then (s0 - 1, s0)
        else (0, 0)
      Option.when(e > s)((s, e, r.warning))
    }.sortBy(_._1)
    val sb  = new StringBuilder
    var pos = 0
    for (s, e, warning) <- ranges if e > pos do
      val from = s.max(pos)
      escapeTo(sb, src.substring(pos, from))
      sb.append(if warning then "<span class=\"ul-warn\">" else "<span class=\"ul-error\">")
      escapeTo(sb, src.substring(from, e))
      sb.append("</span>")
      pos = e
    escapeTo(sb, src.substring(pos))
    sb.append(' ')
    sb.toString

  private def escapeTo(sb: StringBuilder, s: String): Unit =
    s.foreach {
      case '<' => sb.append("&lt;")
      case '>' => sb.append("&gt;")
      case '&' => sb.append("&amp;")
      case c   => sb.append(c)
    }

  /** 行が見えていなければ、見える位置までスクロールする (選択は変えない) */
  private def revealLine(ta: dom.HTMLTextAreaElement, line: Int): Unit =
    val lines      = ta.value.count(_ == '\n') + 1
    val lineHeight = (ta.scrollHeight - 20).toDouble / lines
    val y          = 10 + (line - 1) * lineHeight
    if y < ta.scrollTop || y + lineHeight > ta.scrollTop + ta.clientHeight then
      ta.scrollTop = (y - ta.clientHeight / 3).max(0)

  private def handleKey(ta: dom.HTMLTextAreaElement, e: dom.KeyboardEvent, onRun: () => Unit, onSubmit: () => Unit): Unit =
    val mod = e.ctrlKey || e.metaKey
    if e.key == "Enter" && mod then
      e.preventDefault()
      if e.shiftKey then onSubmit() else onRun()
    else if e.key == "Tab" && !mod && !e.altKey then
      e.preventDefault()
      if e.shiftKey then outdent(ta) else indent(ta)
    else if e.key == "Enter" && !e.shiftKey && !e.altKey && !e.isComposing then
      e.preventDefault()
      val text      = ta.value
      val pos       = ta.selectionStart
      val lineStart = text.lastIndexOf('\n', pos - 1) + 1
      val before    = text.substring(lineStart, pos)
      val base      = before.takeWhile(c => c == ' ' || c == '\t')
      val extra     = if before.trim.endsWith("{") then Indent else ""
      insert(ta, "\n" + base + extra)
    else if e.key == "}" && !mod then
      val text      = ta.value
      val pos       = ta.selectionStart
      val lineStart = text.lastIndexOf('\n', pos - 1) + 1
      val before    = text.substring(lineStart, pos)
      if before.nonEmpty && before.forall(_ == ' ') && ta.selectionStart == ta.selectionEnd then
        e.preventDefault()
        ta.setSelectionRange(lineStart, pos)
        insert(ta, before.drop(Indent.length) + "}")

  /** 選択範囲が複数行なら各行を字下げ、そうでなければカーソル位置に空白を入れる */
  private def indent(ta: dom.HTMLTextAreaElement): Unit =
    val text  = ta.value
    val start = ta.selectionStart
    val end   = ta.selectionEnd
    if text.substring(start, end).contains('\n') then
      val lineStart = text.lastIndexOf('\n', start - 1) + 1
      val block     = text.substring(lineStart, end)
      val replaced  = block.split("\n", -1).map(Indent + _).mkString("\n")
      ta.setSelectionRange(lineStart, end)
      insert(ta, replaced)
      ta.setSelectionRange(start + Indent.length, lineStart + replaced.length)
    else insert(ta, Indent)

  private def outdent(ta: dom.HTMLTextAreaElement): Unit =
    val text      = ta.value
    val start     = ta.selectionStart
    val end       = ta.selectionEnd
    val lineStart = text.lastIndexOf('\n', start - 1) + 1
    val block     = text.substring(lineStart, end)
    val lines     = block.split("\n", -1)
    val replaced  = lines.map(l => l.drop(l.takeWhile(_ == ' ').length.min(Indent.length))).mkString("\n")
    if replaced != block then
      val firstRemoved = lines.head.length - replaced.split("\n", -1).head.length
      ta.setSelectionRange(lineStart, end)
      insert(ta, replaced)
      val newStart = (start - firstRemoved).max(lineStart)
      ta.setSelectionRange(newStart, if start == end then newStart else lineStart + replaced.length)

  /** 取り消し (Ctrl+Z) の履歴が残るよう、可能なら execCommand で挿入する */
  private def insert(ta: dom.HTMLTextAreaElement, s: String): Unit =
    ta.focus()
    val ok =
      try dom.document.execCommand("insertText", false, s)
      catch case _: Throwable => false
    if !ok then
      val start = ta.selectionStart
      val end   = ta.selectionEnd
      ta.value = ta.value.substring(0, start) + s + ta.value.substring(end)
      ta.setSelectionRange(start + s.length, start + s.length)
      ta.dispatchEvent(new dom.Event("input", new dom.EventInit { bubbles = true }))

  private def goToLine(ta: dom.HTMLTextAreaElement, line: Long): Unit =
    val lines = ta.value.split("\n", -1)
    val idx   = (line.toInt - 1).max(0).min(lines.length - 1)
    val start = lines.take(idx).map(_.length + 1).sum
    ta.focus()
    ta.setSelectionRange(start, start + lines(idx).length)
    val lineHeight = ta.scrollHeight.toDouble / lines.length
    ta.scrollTop = (idx * lineHeight - ta.clientHeight / 3).max(0)
