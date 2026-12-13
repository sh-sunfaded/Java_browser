package javabrowser.client

import com.raquo.laminar.api.L.*

import javabrowser.shared.*

/** デバッグの状態 (画面側) */
enum DebugUi:
  case Starting
  case Active(state: DebugState, busy: Boolean, code: String, changed: Set[String])
  case Failed(message: String)

/** 実行欄の位置に表示するデバッグ操作パネル */
object DebugPanel:

  final case class Actions(
      send: String => Unit, // continue / stepOver / stepInto / stepOut / pause / stop
      restart: () => Unit,
      close: () => Unit,
      selectFrame: Int => Unit
  )

  def apply(
      debug: Signal[Option[DebugUi]],
      selectedFrame: Signal[Int],
      codeNow: Signal[String],
      actions: Actions,
      compileView: (CompileResult, String) => HtmlElement
  ): HtmlElement =
    val active = debug.map {
      case Some(a: DebugUi.Active) => Some(a)
      case _                       => None
    }
    val status   = active.map(_.map(_.state.status).getOrElse(""))
    val canStep  = active.map(_.exists(a => a.state.status == "paused" && !a.busy))
    val running  = status.map(_ == "running")
    val finished = debug.map {
      case Some(DebugUi.Active(s, _, _, _)) => s.status == "terminated" || s.status == "compileError"
      case Some(DebugUi.Failed(_))          => true
      case _                                => false
    }

    def stepButton(label: String, key: String, action: String, help: String) =
      button(
        cls := "btn dbg-btn",
        title := s"$help ($key)",
        disabled <-- canStep.map(!_),
        span(label),
        htmlTag("kbd")(key),
        onClick --> { _ => actions.send(action) }
      )

    div(
      cls := "debug-panel",
      div(
        cls := "debug-head",
        span(cls := "debug-title", "デバッグ"),
        stepButton("▶ 続行", "F8", "continue", "次のブレークポイントまで実行する"),
        stepButton("ステップオーバー", "F10", "stepOver", "この行を実行して、次の行で止まる (メソッドの中には入らない)"),
        stepButton("ステップイン", "F11", "stepInto", "この行で呼ぶメソッドの中に入って止まる"),
        stepButton("ステップアウト", "Shift+F11", "stepOut", "今のメソッドを最後まで実行して、呼び出し元に戻る"),
        button(
          cls := "btn dbg-btn dbg-icon",
          title := "一時停止: 動いているプログラムをその場で止める (F8)",
          aria.label := "一時停止",
          disabled <-- running.map(!_),
          "❚❚",
          onClick --> { _ => actions.send("pause") }
        ),
        button(
          cls := "btn dbg-btn dbg-icon dbg-stop",
          title := "停止: プログラムを終了させる",
          aria.label := "停止",
          disabled <-- finished,
          "■",
          onClick --> { _ => actions.send("stop") }
        ),
        span(cls := "spacer"),
        button(cls := "btn subtle small", "↻ 最初から", onClick --> { _ => actions.restart() }),
        button(cls := "btn subtle small", "× 閉じる", onClick --> { _ => actions.close() })
      ),
      div(cls := "debug-status", child <-- debug.map(statusLine)),
      child <-- active.combineWith(codeNow).map {
        case (Some(a), now) if a.code != now && a.state.status != "terminated" =>
          div(cls := "tip", "デバッグを始めた後にコードが変更されています。変更を反映するには「↻ 最初から」を押してください。")
        case _ => emptyNode
      },
      child <-- debug.map {
        case Some(DebugUi.Active(s, _, code, _)) if s.status == "compileError" =>
          div(cls := "debug-compile", compileView(s.compile, code))
        case Some(DebugUi.Failed(msg)) =>
          div(cls := "error-box", s"デバッグを続けられませんでした: $msg")
        case _ => emptyNode
      },
      div(
        cls := "debug-body",
        div(
          cls := "debug-col debug-vars",
          div(cls := "io-label", "変数"),
          child <-- active.combineWith(selectedFrame).map {
            case (Some(a), i) if a.state.status == "paused" =>
              a.state.frames.lift(i) match
                case Some(f) if f.variables.nonEmpty => variablesTable(f, if i == 0 then a.changed else Set.empty)
                case Some(_)                         => div(cls := "hint", "このメソッドには、まだ変数がありません。")
                case None                            => div(cls := "hint", "表示できる変数がありません。")
            case (Some(a), _) if a.state.status == "running" => div(cls := "hint", "一時停止すると、その時点の変数の値が表示されます。")
            case _ => div(cls := "hint", "ブレークポイントで止まると、変数の値が表示されます。")
          }
        ),
        div(
          cls := "debug-col debug-frames",
          div(cls := "io-label", "呼び出し履歴"),
          child <-- active.combineWith(selectedFrame).map {
            case (Some(a), sel) if a.state.status == "paused" && a.state.frames.nonEmpty =>
              ol(
                cls := "frame-list",
                a.state.frames.zipWithIndex.map { (f, i) =>
                  li(
                    button(
                      cls := "frame",
                      cls("selected") := i == sel,
                      onClick --> { _ => actions.selectFrame(i) },
                      span(cls := "frame-method", f.method),
                      span(cls := "frame-line", s"${f.line} 行目")
                    )
                  )
                }
              )
            case _ => div(cls := "hint", "一時停止中のメソッドの呼び出し順 (上が今いるメソッド) が表示されます。")
          }
        ),
        div(
          cls := "debug-col debug-out",
          div(cls := "io-label", "出力"),
          child <-- active.map {
            case Some(a) if a.state.stdout.nonEmpty || a.state.stderr.nonEmpty =>
              div(
                if a.state.stdout.nonEmpty then pre(cls := "io-box actual", a.state.stdout) else emptyNode,
                if a.state.stderr.nonEmpty then pre(cls := "stderr", a.state.stderr) else emptyNode,
                if a.state.truncated then div(cls := "muted", "※ 出力が多すぎるため、途中から省略しています。") else emptyNode
              )
            case _ => div(cls := "hint", "(まだ出力はありません)")
          }
        )
      )
    )

  private def statusLine(d: Option[DebugUi]): HtmlElement = d match
    case None | Some(DebugUi.Starting) =>
      div(cls := "running", HomePage.spinner, "コンパイルして、デバッグを開始しています…")
    case Some(DebugUi.Failed(_)) =>
      div(cls := "dbg-state dbg-ended", "デバッグは終了しました。")
    case Some(DebugUi.Active(s, busy, _, _)) =>
      s.status match
        case "paused" =>
          div(
            cls := "dbg-state dbg-paused",
            strong(s"⏸ ${s.line} 行目で一時停止中"),
            span(cls := "dbg-reason", s.reason),
            span(cls := "muted", "（色の付いた行は、これから実行する行です）")
          )
        case "running" =>
          div(cls := "running", HomePage.spinner, if busy then "実行しています…" else "実行中… ブレークポイントに来ると止まります。")
        case "compileError" =>
          div(cls := "dbg-state dbg-ended", "コンパイルエラーがあるため、デバッグを開始できません。")
        case _ =>
          val code = s.exitCode.map(c => s"終了コード $c").getOrElse("強制終了")
          div(
            cls := "dbg-state dbg-ended",
            strong(s"■ プログラムが終了しました ($code)"),
            if s.reason.nonEmpty then span(cls := "dbg-reason", s.reason) else emptyNode
          )

  private def variablesTable(f: DebugFrame, changed: Set[String]): HtmlElement =
    table(
      cls := "var-table",
      thead(tr(th("名前"), th("型"), th("値"))),
      tbody(
        f.variables.map { v =>
          tr(
            cls("var-changed") := changed(v.name),
            td(cls := "var-name", v.name),
            td(cls := "var-type", v.typeName),
            td(cls := "var-value", v.value)
          )
        }
      )
    )
