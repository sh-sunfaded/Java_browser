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
object CodeEditor:
  private val Indent = "    "

  def apply(
      code: Var[String],
      errorLines: Signal[Set[Long]],
      jumpTo: EventStream[Long],
      onRun: () => Unit,
      onSubmit: () => Unit
  ): HtmlElement =
    val gutterEl = div(
      cls := "gutter",
      children <-- code.signal
        .map(c => c.count(_ == '\n') + 1)
        .distinct
        .combineWith(errorLines)
        .map { (count, errs) =>
          (1 to count).toList.map(i => div(cls := "ln", cls("ln-error") := errs.contains(i.toLong), i.toString))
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
        highlightEl.ref.scrollTop = t.scrollTop
        highlightEl.ref.scrollLeft = t.scrollLeft
      },
      inContext { el =>
        List(
          onKeyDown --> { e => handleKey(el.ref, e, onRun, onSubmit) },
          jumpTo --> { line => goToLine(el.ref, line) }
        )
      }
    )

    div(cls := "editor", gutterEl, div(cls := "code-area", highlightEl, area))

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
