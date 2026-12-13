package javabrowser.client

import com.raquo.laminar.api.L.*

/** エラーストライプ: エディタの右端に、ファイル全体の指摘の位置を縦に並べて表示する。
  *
  *   - 上の四角: 全体の状態 (✓ 問題なし / エラー / 警告・改善のヒント)。押すと最初の指摘へ移動
  *   - 印: 行の位置に比例した高さに表示。マウスを乗せるとメッセージ、押すとその行へ移動
  *   - ブレークポイントと、デバッグで一時停止している行も細い印で表示する
  */
object ErrorStripe:

  def apply(marks: Signal[EditorMarks], lineCount: Signal[Int], jump: Int => Unit): HtmlElement =
    div(
      cls := "error-stripe",
      child <-- marks.map(m => status(m.errors, jump)),
      div(
        cls := "stripe-track",
        children <-- marks.combineWith(lineCount).map { (m, count) =>
          def pos(line: Int): String =
            val frac = if count <= 1 then 0.0 else (line - 1).toDouble / count
            f"${frac * 100}%.3f%%"

          val bps = m.breakpoints.toList.sorted.map { l =>
            div(cls := "stripe-mark sm-bp", top := pos(l), title := s"$l 行目: ブレークポイント", onClick --> { _ => jump(l) })
          }
          val cur = m.currentLine.toList.map { l =>
            div(cls := "stripe-mark sm-current", top := pos(l), title := s"$l 行目: デバッグで一時停止中", onClick --> { _ => jump(l) })
          }
          val problems = EditorMarks.worstByLine(m.errors).values.toList.sortBy(_.line).map { r =>
            val all = m.errors.filter(_.line == r.line).map(e => s"${e.label}: ${e.message}").mkString("\n")
            div(
              cls := s"stripe-mark sm-${r.severity}",
              top := pos(r.line),
              title := s"${r.line} 行目\n$all",
              onClick --> { _ => jump(r.line) }
            )
          }
          bps ++ cur ++ problems
        }
      )
    )

  private def status(errors: List[EditorMarks.Range], jump: Int => Unit): HtmlElement =
    val count = errors.groupBy(_.severity).view.mapValues(_.size).toMap.withDefaultValue(0)
    val (kind, symbol) =
      if count("error") > 0 then ("error", "✕")
      else if count("warning") > 0 then ("warning", "!")
      else if count("inspection") > 0 then ("inspection", "i")
      else ("ok", "✓")
    val summary =
      if errors.isEmpty then "問題は見つかりません"
      else
        List("error" -> "エラー", "warning" -> "警告", "inspection" -> "改善のヒント")
          .collect { case (k, label) if count(k) > 0 => s"$label ${count(k)} 件" }
          .mkString(" / ") + "\nクリック、または F2 / Shift+F2 で次 / 前の指摘へ移動"
    val first = errors.sortBy(r => (if r.severity == "error" then 0 else 1, r.line)).headOption
    button(
      cls := s"stripe-status ss-$kind",
      title := summary,
      aria.label := summary,
      symbol,
      onClick --> { _ => first.foreach(r => jump(r.line)) }
    )
