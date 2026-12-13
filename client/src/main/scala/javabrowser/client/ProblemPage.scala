package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import scala.concurrent.ExecutionContext.Implicits.global
import scala.util.{Failure, Success}

import javabrowser.shared.*

/** 問題画面。
  *
  * 左: 問題文と入力例・出力例 / 右: エディタ、入力例を選んで「実行」する欄、「提出」ボタン。
  * 提出すると確認ダイアログの後、全テストケースの採点結果を一覧で表示する。
  */
object ProblemPage:

  /** 実行欄の状態 */
  private enum RunState:
    case Idle
    case Running
    case Ran(res: RunResponse, code: String, expected: Option[TestCase])
    case Failed(message: String)

  /** 提出ダイアログの状態 */
  private enum SubmitState:
    case Confirm
    case Running
    case Done(res: SubmitResponse, code: String)
    case Failed(message: String)

  def apply(id: String): HtmlElement =
    val detail = Var[Option[Either[String, ProblemDetail]]](None)
    Api.problem(id).onComplete {
      case Success(d) => detail.set(Some(Right(d)))
      case Failure(e) => detail.set(Some(Left(e.getMessage)))
    }
    div(
      cls := "problem-page",
      child <-- detail.signal.map {
        case None              => div(cls := "loading", HomePage.spinner, "問題を読み込んでいます…")
        case Some(Left(error)) => div(cls := "error-box", s"問題を読み込めませんでした: $error")
        case Some(Right(d))    => loaded(d)
      }
    )

  private def loaded(d: ProblemDetail): HtmlElement =
    val code       = Var(Store.code(d.id).getOrElse(d.starterCode))
    val selected   = Var(if d.tests.nonEmpty then 0 else -1) // -1 = 自由入力
    val freeStdin  = Var("")
    val freeArgs   = Var("")
    val runState   = Var[RunState](RunState.Idle)
    val submit     = Var[Option[SubmitState]](None)
    val answer     = Var[Option[Either[String, Answer]]](None)
    val saveStatus = Var("")
    val jumpBus    = new EventBus[Long]

    val running = runState.signal.map(_ == RunState.Running)

    val errorLines: Signal[Set[Long]] = runState.signal.combineWith(submit.signal).map {
      case (_, Some(SubmitState.Done(r, _))) if !r.compile.success => errorLinesOf(r.compile)
      case (RunState.Ran(r, _, _), _) =>
        errorLinesOf(r.compile) ++ r.execution.flatMap(e => Hints.runtime(e.stderr)).flatMap(_.line)
      case _ => Set.empty
    }

    def parseArgs(s: String) = s.trim.split("\\s+").filter(_.nonEmpty).toList

    def run(): Unit =
      if runState.now() != RunState.Running then
        val snapshot = code.now()
        val (input, args, expected) = d.tests.lift(selected.now()) match
          case Some(t) => (t.stdin, t.args, Some(t))
          case None    => (freeStdin.now(), parseArgs(freeArgs.now()), None)
        runState.set(RunState.Running)
        Api.run(RunRequest(snapshot, input, args)).onComplete {
          case Success(r) => runState.set(RunState.Ran(r, snapshot, expected))
          case Failure(e) => runState.set(RunState.Failed(e.getMessage))
        }

    def openSubmit(): Unit =
      if submit.now().isEmpty then submit.set(Some(SubmitState.Confirm))

    def doSubmit(): Unit =
      val snapshot = code.now()
      submit.set(Some(SubmitState.Running))
      Api.submit(SubmitRequest(d.id, snapshot)).onComplete {
        case Success(r) =>
          if r.accepted then Store.markSolved(d.id)
          submit.set(Some(SubmitState.Done(r, snapshot)))
        case Failure(e) => submit.set(Some(SubmitState.Failed(e.getMessage)))
      }

    def closeSubmit(): Unit =
      if !submit.now().contains(SubmitState.Running) then submit.set(None)

    def reset(): Unit =
      if dom.window.confirm("エディタの内容を最初の状態に戻しますか？\n(いま書いているコードは消えます)") then
        code.set(d.starterCode)
        Store.clearCode(d.id)
        saveStatus.set("")
        runState.set(RunState.Idle)

    def loadAnswer(): Unit =
      if answer.now().isEmpty then
        Api.answer(d.id).onComplete {
          case Success(a) => answer.set(Some(Right(a)))
          case Failure(e) => answer.set(Some(Left(e.getMessage)))
        }

    // ---------------- 入力中のエラー検査 (サーバの javac でコンパイルだけ行う)
    val checked  = Var[Option[(String, CompileResult)]](None)
    var checkSeq = 0
    def check(): Unit =
      checkSeq += 1
      val seq      = checkSeq
      val snapshot = code.now()
      Api.check(snapshot).onComplete {
        case Success(r) if seq == checkSeq => checked.set(Some(snapshot -> r))
        case _                             => ()
      }
    // 今のコードに対する結果だけ (位置がずれるので、古い結果の波線は出さない)
    val freshCheck: Signal[Option[CompileResult]] = code.signal.combineWith(checked.signal).map {
      case (c, Some((snap, r))) if snap == c => Some(r)
      case _                                 => None
    }

    // ---------------- デバッガ
    val breakpoints   = Var(Set.empty[Int])
    val debug         = Var[Option[DebugUi]](None)
    val selectedFrame = Var(0)
    val revealBus     = new EventBus[Int]
    var debugSeq      = 0

    def currentInput(): (String, List[String]) =
      d.tests.lift(selected.now()) match
        case Some(t) => (t.stdin, t.args)
        case None    => (freeStdin.now(), parseArgs(freeArgs.now()))

    def applyDebug(s: DebugState, startedCode: String): Unit =
      if debug.now().nonEmpty then
        // 一時停止のたびに、前回から値が変わった変数を調べる
        val before = debug.now() match
          case Some(DebugUi.Active(old, _, _, _)) => old.frames.headOption
          case _                                  => None
        val changed = (before, s.frames.headOption) match
          case (Some(b), Some(a)) if b.method == a.method =>
            val old = b.variables.map(v => v.name -> v.value).toMap
            a.variables.filter(v => old.get(v.name).exists(_ != v.value) || !old.contains(v.name)).map(_.name).toSet
          case _ => Set.empty[String]
        debug.set(Some(DebugUi.Active(s, busy = false, startedCode, changed)))
        if s.status == "paused" then
          selectedFrame.set(0)
          if s.line > 0 then revealBus.emit(s.line)
        if s.status == "running" then sendDebug("wait")

    def sendDebug(action: String): Unit =
      debug.now() match
        case Some(a @ DebugUi.Active(s, _, startedCode, _)) if s.sessionId.nonEmpty && s.status != "terminated" =>
          debugSeq += 1
          val seq = debugSeq
          if action != "wait" then debug.set(Some(a.copy(busy = true)))
          Api.debugCommand(s.sessionId, DebugCommand(action, breakpoints.now().toList.sorted)).onComplete {
            case Success(ns) if seq == debugSeq => applyDebug(ns, startedCode)
            case Failure(e) if seq == debugSeq  => if debug.now().nonEmpty then debug.set(Some(DebugUi.Failed(e.getMessage)))
            case _                              => ()
          }
        case _ => ()

    def stopQuietly(): Unit =
      debugSeq += 1
      debug.now() match
        case Some(DebugUi.Active(s, _, _, _)) if s.sessionId.nonEmpty && s.status != "terminated" =>
          Api.debugCommand(s.sessionId, DebugCommand("stop", Nil)) // 結果は使わない
        case _ => ()

    def startDebug(): Unit =
      if !debug.now().contains(DebugUi.Starting) then
        stopQuietly()
        debugSeq += 1
        val seq            = debugSeq
        val snapshot       = code.now()
        val (input, args)  = currentInput()
        debug.set(Some(DebugUi.Starting))
        Api.debugStart(DebugStartRequest(snapshot, input, args, breakpoints.now().toList.sorted)).onComplete {
          case Success(s) if seq == debugSeq => debug.set(Some(DebugUi.Active(s, false, snapshot, Set.empty))); applyDebug(s, snapshot)
          case Failure(e) if seq == debugSeq => if debug.now().nonEmpty then debug.set(Some(DebugUi.Failed(e.getMessage)))
          case _                             => ()
        }

    def closeDebug(): Unit =
      stopQuietly()
      debug.set(None)

    def toggleBreakpoint(line: Int): Unit =
      breakpoints.update(bs => if bs(line) then bs - line else bs + line)

    def debugKey(e: dom.KeyboardEvent): Unit =
      val status = debug.now() match
        case Some(DebugUi.Active(s, _, _, _)) => s.status
        case _                                => ""
      val action = e.key match
        case "F8" if status == "paused"  => Some("continue")
        case "F8" if status == "running" => Some("pause")
        case "F10"                       => Some("stepOver")
        case "F11" if e.shiftKey         => Some("stepOut")
        case "F11"                       => Some("stepInto")
        case _                           => None
      action.foreach { a =>
        e.preventDefault()
        sendDebug(a)
      }

    val editorMarks: Signal[EditorMarks] = freshCheck.combineWith(breakpoints.signal, debug.signal).map { (r, bps, dbg) =>
      val errors = r.toList.flatMap(_.diagnostics).collect {
        case x if x.kind != "note" && x.line > 0 && x.start >= 0 =>
          EditorMarks.Range(x.start.toInt, x.end.toInt, x.line.toInt, x.message, x.kind)
      }
      val current = dbg.collect { case DebugUi.Active(s, _, _, _) if s.status == "paused" && s.line > 0 => s.line }
      EditorMarks(errors, bps, current)
    }

    val number = d.number

    div(
      cls := "problem-root",
      code.signal.changes --> { _ => saveStatus.set("編集中…") },
      code.signal.changes.debounce(500) --> { c =>
        if c == d.starterCode then
          Store.clearCode(d.id) // 最初のコードのままなら「未着手」に戻す
          saveStatus.set("")
        else
          Store.saveCode(d.id, c)
          saveStatus.set("✓ 保存済み")
      },
      documentEvents(_.onKeyDown) --> { e => if e.key == "Escape" then closeSubmit() },
      documentEvents(_.onKeyDown) --> { e => if debug.now().nonEmpty then debugKey(e) },
      onMountCallback(_ => check()),
      code.signal.changes.debounce(600) --> { _ => check() },
      onUnmountCallback(_ => stopQuietly()),
      // パンくずと前後の問題
      div(
        cls := "crumbs",
        a(href := "#/", "問題一覧"),
        span(cls := "sep", "›"),
        span(s"${d.chapterLabel} ${d.chapterTitle}"),
        span(cls := "sep", "›"),
        strong(s"$number ${d.title}"),
        span(cls := "spacer"),
        d.prevId.map(p => a(cls := "btn subtle small", href := Main.problemHref(p), "‹ 前の問題")).getOrElse(emptyNode),
        d.nextId.map(n => a(cls := "btn subtle small", href := Main.problemHref(n), "次の問題 ›")).getOrElse(emptyNode)
      ),
      div(
        cls := "split",
        // ---------------- 左: 問題文
        div(
          cls := "pane left",
          div(
            cls := "problem-head",
            div(
              cls := "problem-meta",
              span(cls := s"rank rank-${d.level}", HomePage.levelLabel(d.level)),
              child <-- Store.statuses.map(f => HomePage.statusBadge(f(d.id))),
              span(cls := "muted", s"${d.chapterLabel} ${d.chapterTitle}")
            ),
            h1(span(cls := "pnum", number), d.title),
            if d.reference.nonEmpty then div(cls := "notes-ref", s"📖 教材ノート: ${d.reference}") else emptyNode
          ),
          section("問題文", Markdown.render(d.description)),
          d.tests.zipWithIndex.map { (t, i) =>
            div(
              cls := "example-pair",
              exampleBox(s"入力例${i + 1}", if t.stdin.isEmpty then "(標準入力なし)" else t.stdin, t.args),
              exampleBox(s"出力例${i + 1}", t.expected, Nil)
            )
          },
          div(
            cls := "section",
            div(cls := "section-title", "解説・模範解答"),
            child <-- answer.signal.map {
              case None =>
                div(
                  cls := "answer-gate",
                  p("まずは自分で考えてみましょう。エラーが出たときは、表示される 💡 ヒントも参考にしてください。"),
                  button(cls := "btn", "解説と模範解答を表示する", onClick --> { _ => loadAnswer() })
                )
              case Some(Left(e)) => div(cls := "error-box", e)
              case Some(Right(a)) =>
                div(
                  if a.explanation.nonEmpty then Markdown.render(a.explanation) else emptyNode,
                  pre(cls := "code-block", a.code),
                  button(
                    cls := "btn subtle",
                    "模範解答をエディタに読み込む",
                    onClick --> { _ =>
                      if dom.window.confirm("エディタの内容を模範解答で置き換えますか？\n(いま書いているコードは消えます)") then code.set(a.code)
                    }
                  )
                )
            }
          )
        ),
        // ---------------- 右: エディタ・実行・提出
        div(
          cls := "pane right",
          div(
            cls := "editor-head",
            span(cls := "file-tab", "Main.java"),
            span(cls := "lang", "Java (SE 17)"),
            span(cls := "spacer"),
            span(cls := "save-status", child.text <-- saveStatus.signal),
            label(
              cls := "inline",
              "文字サイズ ",
              select(
                List(12, 14, 16, 18).map(n => option(value := n.toString, s"${n}px")),
                controlled(
                  value <-- Prefs.fontSize.signal.map(_.toString),
                  onChange.mapToValue --> { v => v.toIntOption.foreach(Prefs.setFontSize) }
                )
              )
            ),
            button(
              cls := "btn subtle small",
              child.text <-- Prefs.darkTheme.signal.map(if _ then "☀ ライト" else "🌙 ダーク"),
              onClick --> { _ => Prefs.setDark(!Prefs.darkTheme.now()) }
            ),
            button(cls := "btn subtle small", "リセット", onClick --> { _ => reset() })
          ),
          div(
            cls := "editor-wrap",
            cls <-- Prefs.darkTheme.signal.map(if _ then "theme-dark" else "theme-light"),
            cls <-- Prefs.fontSize.signal.map(n => s"fs-$n"),
            CodeEditor(
              code,
              errorLines,
              jumpBus.events,
              () => run(),
              () => openSubmit(),
              editorMarks,
              toggleBreakpoint,
              revealBus.events
            )
          ),
          // 入力中のエラー検査の結果
          div(
            cls := "check-bar",
            child <-- checked.signal.combineWith(code.signal).map {
              case (None, _)            => span(cls := "check-pending", "コードを確認しています…")
              case (Some((snap, r)), c) => checkSummary(r, stale = snap != c, jumpBus)
            },
            span(cls := "spacer"),
            span(cls := "check-help", "F2: 次の指摘 / 行番号クリック: ブレークポイント")
          ),
          // 実行欄
          div(
            cls := "run-panel",
            cls("debugging") <-- debug.signal.map(_.isDefined),
            child <-- debug.signal.map(_.isDefined).distinct.map {
              case true =>
                DebugPanel(
                  debug.signal,
                  selectedFrame.signal,
                  code.signal,
                  DebugPanel.Actions(
                    sendDebug,
                    () => startDebug(),
                    () => closeDebug(),
                    i =>
                      selectedFrame.set(i)
                      debug.now().collect { case DebugUi.Active(s, _, _, _) => s.frames.lift(i).map(_.line) }.flatten.foreach(revealBus.emit)
                  ),
                  (r, c) => compileView(r, c, jumpBus)
                )
              case false =>
                div(
                  cls := "run-normal",
                  div(
                    cls := "run-head",
                    div(
                      cls := "input-tabs",
                      d.tests.indices.map { i =>
                        button(cls := "itab", cls("active") <-- selected.signal.map(_ == i), s"入力例${i + 1}", onClick --> { _ => selected.set(i) })
                      },
                      button(cls := "itab", cls("active") <-- selected.signal.map(_ == -1), "自由入力", onClick --> { _ => selected.set(-1) })
                    ),
                    span(cls := "spacer"),
                    span(cls := "kbd-hint", kbd("Ctrl"), "+", kbd("Enter")),
                    button(cls := "btn primary", disabled <-- running, child.text <-- running.map(if _ then "実行中…" else "▶ 実行"), onClick --> { _ => run() }),
              button(
                cls := "btn debug",
                title := "ブレークポイント (行番号をクリック) で止めながら実行します。ブレークポイントがなければ main の先頭で止まります。",
                "デバッグ",
                onClick --> { _ => startDebug() }
              )
                  ),
                  div(
                    cls := "run-body",
                    div(
                      cls := "io-in",
                      div(cls := "io-label", "入力"),
                      child <-- selected.signal.map { i =>
                        d.tests.lift(i) match
                          case Some(t) =>
                            div(
                              if t.args.nonEmpty then div(cls := "tc-args", "コマンドライン引数: ", codeTag(t.args.mkString(" "))) else emptyNode,
                              pre(cls := "io-box", if t.stdin.isEmpty then "(標準入力なし)" else t.stdin)
                            )
                          case None =>
                            div(
                              textArea(cls := "stdin", spellCheck := false, placeholder := "標準入力に渡す内容を入力", controlled(value <-- freeStdin, onInput.mapToValue --> freeStdin)),
                              input(typ := "text", cls := "args", placeholder := "コマンドライン引数 (空白区切り・任意)", controlled(value <-- freeArgs, onInput.mapToValue --> freeArgs))
                            )
                      }
                    ),
                    div(
                      cls := "io-out",
                      div(cls := "io-label", "出力"),
                      child <-- runState.signal.map(s => runView(s, jumpBus))
                    )
                  )
                )
            }
          ),
          // 提出
          div(
            cls := "submit-bar",
            span(cls := "muted", "入力例で動作を確認できたら、全テストケースで採点します。"),
            span(cls := "spacer"),
            span(cls := "kbd-hint", kbd("Ctrl"), "+", kbd("Shift"), "+", kbd("Enter")),
            button(cls := "btn submit", "提出する", onClick --> { _ => openSubmit() })
          )
        )
      ),
      // 提出ダイアログ
      child <-- submit.signal.map {
        case None    => emptyNode
        case Some(s) => submitDialog(s, d, () => doSubmit(), () => closeSubmit(), jumpBus)
      }
    )

  private def codeTag(s: String): HtmlElement = com.raquo.laminar.api.L.code(s)

  private def kbd(s: String): HtmlElement = htmlTag("kbd")(s)

  private def section(title: String, body: HtmlElement): HtmlElement =
    div(cls := "section", div(cls := "section-title", title), body)

  private def exampleBox(title: String, text: String, args: List[String]): HtmlElement =
    div(
      cls := "example-box",
      div(
        cls := "example-title",
        span(title),
        span(cls := "spacer"),
        button(
          cls := "copy",
          "コピー",
          onClick --> { e =>
            dom.window.navigator.clipboard.writeText(text)
            e.target.asInstanceOf[dom.HTMLElement].textContent = "コピーしました"
          }
        )
      ),
      if args.nonEmpty then div(cls := "tc-args", "コマンドライン引数: ", codeTag(args.mkString(" "))) else emptyNode,
      pre(text)
    )

  private def errorLinesOf(c: CompileResult): Set[Long] =
    c.diagnostics.filter(_.kind == "error").map(_.line).toSet

  // ------------------------------------------------------------------ 実行欄

  private def runView(s: RunState, jumpBus: EventBus[Long]): HtmlElement =
    s match
      case RunState.Idle =>
        div(cls := "hint", "入力例を選んで「▶ 実行」を押すと、ここに出力が表示されます。")
      case RunState.Running =>
        div(cls := "running", HomePage.spinner, "コンパイルして実行しています…")
      case RunState.Failed(msg) =>
        div(cls := "error-box", s"サーバと通信できませんでした: $msg\nサーバ (sbt server/run) が起動しているか確認してください。")
      case RunState.Ran(r, code, expected) =>
        if !r.compile.success then compileView(r.compile, code, jumpBus)
        else
          div(
            compileView(r.compile, code, jumpBus),
            r.execution.map(e => executionView(e, expected, jumpBus)).getOrElse(emptyNode)
          )

  // ------------------------------------------------------------------ 提出ダイアログ

  private def submitDialog(s: SubmitState, d: ProblemDetail, doSubmit: () => Unit, close: () => Unit, jumpBus: EventBus[Long]): HtmlElement =
    div(
      cls := "modal-backdrop",
      onClick --> { e => if e.target == e.currentTarget then close() },
      div(
        cls := "modal",
        s match
          case SubmitState.Confirm =>
            div(
              h2("提出前の確認"),
              p(s"現在のコードを、テストケース ${d.tests.size} 件すべてで実行して採点します。"),
              ul(
                cls := "checklist",
                li("入力例で「実行」して、出力を確かめましたか？"),
                li("出力の形式 (空白・記号・改行) は出力例と同じですか？")
              ),
              div(
                cls := "modal-actions",
                button(cls := "btn subtle", "キャンセル", onClick --> { _ => close() }),
                button(cls := "btn submit", "提出する", onClick --> { _ => doSubmit() })
              )
            )
          case SubmitState.Running =>
            div(h2("採点中"), div(cls := "running", HomePage.spinner, s"テストケース ${d.tests.size} 件で実行しています…"))
          case SubmitState.Failed(msg) =>
            div(
              h2("提出できませんでした"),
              div(cls := "error-box", s"サーバと通信できませんでした: $msg"),
              div(cls := "modal-actions", button(cls := "btn", "閉じる", onClick --> { _ => close() }))
            )
          case SubmitState.Done(r, code) => resultView(r, code, d, close, jumpBus)
      )
    )

  private def resultView(r: SubmitResponse, code: String, d: ProblemDetail, close: () => Unit, jumpBus: EventBus[Long]): HtmlElement =
    val passed = r.cases.count(_.passed)
    div(
      cls := "result",
      if r.accepted then
        div(cls := "result-banner ok", div(cls := "result-big", "正解"), div(s"全 ${r.cases.size} ケースに合格しました。おめでとうございます！"))
      else if !r.compile.success then
        div(cls := "result-banner ng", div(cls := "result-big", "コンパイルエラー"), div("エラーを直してから、もう一度提出してください。"))
      else
        div(cls := "result-banner ng", div(cls := "result-big", "不正解"), div(s"${r.cases.size} ケース中 $passed ケース合格")),
      if !r.compile.success then compileView(r.compile, code, jumpBus)
      else
        div(
          table(
            cls := "result-table",
            thead(tr(th("テストケース"), th("判定"), th("実行時間"))),
            tbody(r.cases.map { c =>
              tr(
                td(s"ケース ${c.test.name}"),
                td(span(cls := (if c.passed then "judge ok" else "judge ng"), if c.passed then "〇 正解" else s"✕ ${reason(c)}")),
                td(cls := "num", s"${c.execution.millis} ms")
              )
            })
          ),
          r.cases.filterNot(_.passed).headOption.map { c =>
            div(
              cls := "first-fail",
              h3(s"ケース ${c.test.name} の詳細"),
              if c.test.args.nonEmpty then div(cls := "tc-args", "コマンドライン引数: ", codeTag(c.test.args.mkString(" "))) else emptyNode,
              if c.test.stdin.nonEmpty then div(div(cls := "io-label", "入力"), pre(cls := "io-box", c.test.stdin)) else emptyNode,
              runtimeErrorView(c.execution, Hints.runtime(c.execution.stderr), jumpBus),
              if c.execution.timedOut then emptyNode else diffTable(c.test.expected, c.execution.stdout)
            )
          }.getOrElse(emptyNode)
        ),
      div(
        cls := "modal-actions",
        if r.accepted then
          List(
            button(cls := "btn subtle", "閉じる", onClick --> { _ => close() }),
            d.nextId match
              case Some(n) => a(cls := "btn submit", href := Main.problemHref(n), "次の問題へ ›")
              case None    => a(cls := "btn submit", href := "#/", "問題一覧へ")
          )
        else List(button(cls := "btn primary", "コードを修正する", onClick --> { _ => close() }))
      )
    )

  private def reason(c: CaseResult): String =
    if c.execution.timedOut then "時間切れ"
    else if c.execution.exitCode != 0 then Hints.runtime(c.execution.stderr).map(r => s"実行時エラー (${r.shortName})").getOrElse("異常終了")
    else "不正解 (出力が違います)"

  // ------------------------------------------------------------------ 共通の表示部品

  /** コンパイルエラー: 該当行の抜粋とヒント */
  /** 入力中のエラー検査の結果を 1 行で表示する */
  private def checkSummary(r: CompileResult, stale: Boolean, jumpBus: EventBus[Long]): HtmlElement =
    def of(kind: String) = r.diagnostics.filter(d => d.kind == kind && d.line > 0)
    val errors      = of("error")
    val warnings    = of("warning")
    val inspections = of("inspection")
    div(
      cls := "check-result",
      cls("stale") := stale,
      (errors ++ warnings ++ inspections).headOption match
        case None => span(cls := "check-ok", "✓ 問題は見つかりません")
        case Some(first) =>
          List(
            if errors.nonEmpty then span(cls := "check-err", s"✕ エラー ${errors.size} 件") else emptyNode,
            if warnings.nonEmpty then span(cls := "check-warn", s"⚠ 警告 ${warnings.size} 件") else emptyNode,
            if inspections.nonEmpty then span(cls := "check-inspect", s"💡 改善のヒント ${inspections.size} 件") else emptyNode,
            button(
              cls := "check-first",
              title := "クリックでその行へ移動 (F2 / Shift+F2 で次 / 前の指摘へ)",
              s"${first.line} 行目: ${first.message.linesIterator.nextOption().getOrElse("")}",
              onClick --> { _ => jumpBus.emit(first.line) }
            ),
            Hints.compile(first.message).map(h => span(cls := "check-hint", s"ヒント: $h")).getOrElse(emptyNode)
          )
    )

  private def compileView(c: CompileResult, code: String, jumpBus: EventBus[Long]): HtmlElement =
    if c.diagnostics.isEmpty then div()
    else
      val lines  = code.split("\n", -1)
      val errors = c.diagnostics.count(_.kind == "error")
      div(
        cls := "diagnostics",
        div(
          cls := (if c.success then "diag-title warn" else "diag-title err"),
          if c.success then s"コンパイル時の警告 (${c.diagnostics.size} 件)"
          else s"コンパイルエラー (${errors} 件)"
        ),
        c.diagnostics.map { diag =>
          div(
            cls := s"diag ${diag.kind}",
            div(
              cls := "diag-head",
              span(cls := "diag-kind", diag.kind match
                case "error"   => "エラー"
                case "warning" => "警告"
                case _         => "情報"
              ),
              if diag.line > 0 then
                a(href := "#", s"${diag.line} 行目へ移動", onClick.preventDefault --> { _ => jumpBus.emit(diag.line) })
              else emptyNode
            ),
            div(cls := "diag-msg", diag.message.linesIterator.toList.headOption.getOrElse("")),
            lines.lift((diag.line - 1).toInt).filter(_ => diag.line > 0).map { src =>
              val col = (diag.column - 1).toInt.max(0).min(src.length)
              pre(cls := "excerpt", s"${diag.line} | $src\n${" " * (diag.line.toString.length + 3 + col)}^")
            }.getOrElse(emptyNode),
            Hints.compile(diag.message).map(h => div(cls := "tip", "💡 ", h)).getOrElse(emptyNode)
          )
        }
      )

  /** 1 回分の実行結果 */
  private def executionView(e: Execution, expected: Option[TestCase], jumpBus: EventBus[Long]): HtmlElement =
    val rt = Hints.runtime(e.stderr)
    div(
      cls := "execution",
      div(
        cls := "exec-status",
        if e.timedOut then span(cls := "bad", "⏱ 時間切れ")
        else if e.exitCode != 0 then span(cls := "bad", rt.map(r => s"⚠ 実行時エラー (${r.shortName})").getOrElse(s"⚠ 異常終了 (終了コード ${e.exitCode})"))
        else span(cls := "good", "実行完了"),
        span(cls := "time", s"実行時間 ${e.millis} ms"),
        if e.truncated then span(cls := "bad", "出力が長すぎるため途中までを表示") else emptyNode
      ),
      runtimeErrorView(e, rt, jumpBus),
      pre(cls := "io-box actual", if e.stdout.isEmpty then "(出力なし)" else e.stdout),
      expected match
        case Some(t) if !e.timedOut =>
          val n = t.name.toIntOption.map(_.toString).getOrElse(t.name)
          if OutputCompare.matches(t.expected, e.stdout) then div(cls := "match ok", s"〇 出力例${n}と一致しました")
          else div(cls := "match ng", s"✕ 出力例${n}と違います", diffTable(t.expected, e.stdout))
        case _ => emptyNode,
      stderrView(e, rt)
    )

  private def runtimeErrorView(e: Execution, rt: Option[Hints.RuntimeError], jumpBus: EventBus[Long]): HtmlElement =
    if e.timedOut then div(cls := "tip", "💡 ", Hints.timeout)
    else
      rt match
        case Some(r) =>
          div(
            cls := "runtime-error",
            div(
              strong(r.shortName),
              if r.detail.nonEmpty then span(s": ${r.detail}") else emptyNode,
              r.line.map(l => a(cls := "jump", href := "#", s"${l} 行目で発生", onClick.preventDefault --> { _ => jumpBus.emit(l) })).getOrElse(emptyNode)
            ),
            Hints.runtimeHint(r).map(h => div(cls := "tip", "💡 ", h)).getOrElse(emptyNode)
          )
        case None => div()

  private def stderrView(e: Execution, rt: Option[Hints.RuntimeError]): HtmlElement =
    if e.stderr.isEmpty then div()
    else if rt.isDefined then
      htmlTag("details")(cls := "stderr-details", htmlTag("summary")("エラーの詳細 (標準エラー出力)"), pre(cls := "stderr", e.stderr))
    else div(div(cls := "io-label", "標準エラー出力"), pre(cls := "stderr", e.stderr))

  /** 期待する出力とあなたの出力を 1 行ずつ並べて比較する */
  private def diffTable(expected: String, actual: String): HtmlElement =
    val e     = OutputCompare.normalize(expected).split("\n", -1)
    val a     = if actual.isEmpty then Array.empty[String] else OutputCompare.normalize(actual).split("\n", -1)
    val count = e.length.max(a.length)
    table(
      cls := "diff-table",
      thead(tr(th("行"), th("期待する出力"), th("あなたの出力"))),
      tbody(
        (0 until count).map { i =>
          val ev = e.lift(i)
          val av = a.lift(i)
          tr(
            cls("diff-ng") := ev != av,
            td(cls := "ln-col", (i + 1).toString, if ev != av then " ✕" else ""),
            td(ev.map(visible).getOrElse("(行なし)")),
            td(av.map(visible).getOrElse("(行なし)"))
          )
        }
      )
    )

  private def visible(s: String): String = if s.isEmpty then "(空行)" else s
