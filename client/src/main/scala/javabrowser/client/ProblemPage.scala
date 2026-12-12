package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future
import scala.util.{Failure, Success}

import javabrowser.shared.*

/** 問題画面: 左に問題文 (タブ切り替え)、右にエディタ・入力・結果 */
object ProblemPage:

  /** 結果パネルに表示する内容 (実行したときのコードも持つ) */
  private enum Output:
    case Idle
    case Running(label: String)
    case Ran(res: RunResponse, code: String, matched: Option[TestCase])
    case Submitted(res: SubmitResponse, code: String)
    case Failed(message: String)

  private enum LeftTab:
    case Statement, Tests, Answer

  private val IdPattern = """ch(\d+)-(\d+)-.*""".r

  /** "ch03-02-arithmetic" → "3-2" */
  def shortNumber(id: String): String = id match
    case IdPattern(c, p) => s"${c.toInt}-${p.toInt}"
    case _               => id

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
    val stdin      = Var(d.tests.headOption.map(_.stdin).getOrElse(""))
    val argLine    = Var(d.tests.headOption.map(_.args.mkString(" ")).getOrElse(""))
    val output     = Var[Output](Output.Idle)
    val answer     = Var[Option[Either[String, Answer]]](None)
    val tab        = Var(LeftTab.Statement)
    val saveStatus = Var("")
    val jumpBus    = new EventBus[Long]

    def isRunning(o: Output) = o match
      case Output.Running(_) => true
      case _                 => false
    val busy = output.signal.map(isRunning)

    val errorLines: Signal[Set[Long]] = output.signal.map {
      case Output.Ran(r, _, _) =>
        errorLinesOf(r.compile) ++ r.execution.flatMap(e => Hints.runtime(e.stderr)).flatMap(_.line)
      case Output.Submitted(r, _) => errorLinesOf(r.compile)
      case _                      => Set.empty
    }

    def parseArgs(s: String) = s.trim.split("\\s+").filter(_.nonEmpty).toList

    def run(): Unit =
      if !isRunning(output.now()) then
        val snapshot = code.now()
        val args     = parseArgs(argLine.now())
        val input    = stdin.now()
        val matched = d.tests.find(t =>
          OutputCompare.normalize(t.stdin) == OutputCompare.normalize(input) && t.args == args
        )
        output.set(Output.Running("コンパイルして実行しています…"))
        finish(Api.run(RunRequest(snapshot, input, args)).map(Output.Ran(_, snapshot, matched)))

    def runWith(t: TestCase): Unit =
      stdin.set(t.stdin)
      argLine.set(t.args.mkString(" "))
      run()

    def submit(): Unit =
      if !isRunning(output.now()) then
        val snapshot = code.now()
        output.set(Output.Running(s"テストケース ${d.tests.size} 件で採点しています…"))
        finish(Api.submit(SubmitRequest(d.id, snapshot)).map { r =>
          if r.accepted then Store.markSolved(d.id)
          Output.Submitted(r, snapshot)
        })

    def finish(f: Future[Output]): Unit =
      f.onComplete {
        case Success(o) => output.set(o)
        case Failure(e) => output.set(Output.Failed(e.getMessage))
      }

    def reset(): Unit =
      if dom.window.confirm("エディタの内容を最初の状態に戻しますか？\n(いま書いているコードは消えます)") then
        code.set(d.starterCode)
        Store.clearCode(d.id)
        saveStatus.set("")
        output.set(Output.Idle)

    def loadAnswer(): Unit =
      if answer.now().isEmpty then
        Api.answer(d.id).onComplete {
          case Success(a) => answer.set(Some(Right(a)))
          case Failure(e) => answer.set(Some(Left(e.getMessage)))
        }

    val number = shortNumber(d.id)

    div(
      cls := "problem-root",
      code.signal.changes --> { _ => saveStatus.set("編集中…") },
      code.signal.changes.debounce(500) --> { c =>
        if c == d.starterCode then
          Store.clearCode(d.id) // 最初のコードのままなら「未着手」に戻す
          saveStatus.set("")
        else
          Store.saveCode(d.id, c)
          saveStatus.set("✓ 自動保存しました")
      },
      // パンくずと前後の問題
      div(
        cls := "crumbs",
        a(href := "#/", "問題一覧"),
        span(cls := "sep", "›"),
        span(s"第${d.chapter}章 ${d.chapterTitle}"),
        span(cls := "sep", "›"),
        strong(s"$number ${d.title}"),
        child <-- Store.statuses.map(f => HomePage.statusBadge(f(d.id))),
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
            cls := "title-row",
            h1(span(cls := "pnum", number), d.title),
            span(cls := "level", title := HomePage.levelLabel(d.level), "★" * d.level, span(cls := "level-text", HomePage.levelLabel(d.level)))
          ),
          if d.reference.nonEmpty then div(cls := "notes-ref", s"📖 教材ノート: ${d.reference}") else emptyNode,
          div(
            cls := "tabs",
            tabButton(tab, LeftTab.Statement, "問題"),
            tabButton(tab, LeftTab.Tests, s"テストケース (${d.tests.size})"),
            tabButton(tab, LeftTab.Answer, "解説・模範解答")
          ),
          child <-- tab.signal.map {
            case LeftTab.Statement =>
              div(
                Markdown.render(d.description),
                d.tests.headOption.map { t =>
                  div(
                    cls := "example",
                    h2("入出力の例"),
                    testCaseBody(t),
                    p(cls := "muted", s"テストケースは全部で ${d.tests.size} 件あります。「テストケース」タブで確認できます。")
                  )
                }.getOrElse(emptyNode)
              )
            case LeftTab.Tests =>
              div(
                p(cls := "muted", "「提出」すると、次のすべてのケースで実行して、出力が期待どおりか判定します。"),
                d.tests.map { t =>
                  div(
                    cls := "testcase",
                    div(
                      cls := "tc-head",
                      span(cls := "tc-name", s"ケース ${t.name}"),
                      span(cls := "spacer"),
                      button(cls := "btn subtle small", "▶ この入力で実行", disabled <-- busy, onClick --> { _ => runWith(t) })
                    ),
                    testCaseBody(t)
                  )
                }
              )
            case LeftTab.Answer =>
              div(
                child <-- answer.signal.map {
                  case None =>
                    div(
                      cls := "answer-gate",
                      p("まずは自分で考えてみましょう。うまくいかないときは、エラーメッセージの 💡 ヒントも参考にしてください。"),
                      button(cls := "btn", "解説と模範解答を表示する", onClick --> { _ => loadAnswer() })
                    )
                  case Some(Left(e)) => div(cls := "error-box", e)
                  case Some(Right(a)) =>
                    div(
                      if a.explanation.nonEmpty then div(h2("解説"), Markdown.render(a.explanation)) else emptyNode,
                      h2("模範解答"),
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
          }
        ),
        // ---------------- 右: エディタ・入力・結果
        div(
          cls := "pane right",
          div(
            cls := "toolbar",
            div(
              cls := "action",
              button(cls := "btn primary", "▶ 実行", disabled <-- busy, onClick --> { _ => run() }),
              span(cls := "action-help", "入力欄の内容で 1 回動かす", br(), kbd("Ctrl"), "+", kbd("Enter"))
            ),
            div(
              cls := "action",
              button(cls := "btn accent", "✔ 提出して採点", disabled <-- busy, onClick --> { _ => submit() }),
              span(cls := "action-help", "全テストケースで判定する", br(), kbd("Ctrl"), "+", kbd("Shift"), "+", kbd("Enter"))
            ),
            span(cls := "spacer"),
            span(cls := "save-status", child.text <-- saveStatus.signal),
            button(cls := "btn subtle small", "最初のコードに戻す", onClick --> { _ => reset() })
          ),
          CodeEditor(code, errorLines, jumpBus.events, () => run(), () => submit()),
          div(
            cls := "bottom",
            // 入力
            div(
              cls := "card input-card",
              div(cls := "card-title", "入力 (「実行」で使用)"),
              label("標準入力"),
              textArea(cls := "stdin", spellCheck := false, placeholder := "Scanner などで読み込む内容", controlled(value <-- stdin, onInput.mapToValue --> stdin)),
              label("コマンドライン引数 (空白区切り)"),
              input(typ := "text", cls := "args", placeholder := "例: 3 5 8", controlled(value <-- argLine, onInput.mapToValue --> argLine)),
              if d.tests.nonEmpty then
                div(
                  cls := "use-case",
                  span(cls := "muted", "テストケースの入力を使う: "),
                  d.tests.map { t =>
                    button(
                      cls := "chip",
                      t.name,
                      onClick --> { _ =>
                        stdin.set(t.stdin)
                        argLine.set(t.args.mkString(" "))
                      }
                    )
                  }
                )
              else emptyNode
            ),
            // 結果
            div(
              cls := "card output",
              div(cls := "card-title", "結果"),
              child <-- output.signal.map(o => outputView(o, d, jumpBus, () => submit()))
            )
          )
        )
      )
    )

  private def tabButton(tab: Var[LeftTab], value: LeftTab, text: String): HtmlElement =
    button(cls := "tab", cls("active") <-- tab.signal.map(_ == value), text, onClick --> { _ => tab.set(value) })

  private def errorLinesOf(c: CompileResult): Set[Long] =
    c.diagnostics.filter(_.kind == "error").map(_.line).toSet

  private def testCaseBody(t: TestCase): HtmlElement =
    div(
      if t.args.nonEmpty then div(cls := "tc-args", "コマンドライン引数: ", code(t.args.mkString(" "))) else emptyNode,
      div(
        cls := "tc-grid",
        div(label("入力"), pre(if t.stdin.isEmpty then "(なし)" else t.stdin)),
        div(label("期待する出力"), pre(t.expected))
      )
    )

  // ------------------------------------------------------------------ 結果表示

  private def outputView(o: Output, d: ProblemDetail, jumpBus: EventBus[Long], resubmit: () => Unit): HtmlElement =
    o match
      case Output.Idle =>
        div(
          cls := "hint",
          p("ここに実行結果が表示されます。"),
          ul(
            li(strong("▶ 実行"), ": 左の「入力」欄の内容を標準入力として 1 回動かします。出力を確かめながら作りましょう。"),
            li(strong("✔ 提出して採点"), ": すべてのテストケースで実行し、正解かどうかを判定します。")
          )
        )
      case Output.Running(label) =>
        div(cls := "running", HomePage.spinner, label)
      case Output.Failed(msg) =>
        div(cls := "error-box", s"サーバと通信できませんでした: $msg\nサーバ (sbt server/run) が起動しているか確認してください。")
      case Output.Ran(r, code, matched) =>
        if !r.compile.success then compileView(r.compile, code, jumpBus)
        else
          div(
            compileView(r.compile, code, jumpBus),
            r.execution.map(e => executionView(e, matched, jumpBus)).getOrElse(emptyNode)
          )
      case Output.Submitted(r, code) =>
        if !r.compile.success then
          div(
            div(cls := "verdict ng", "コンパイルエラーのため採点できませんでした。下のエラーを直してから、もう一度提出してください。"),
            compileView(r.compile, code, jumpBus)
          )
        else
          val passed = r.cases.count(_.passed)
          div(
            if r.accepted then
              div(
                cls := "verdict ok",
                div(cls := "verdict-main", s"🎉 正解です！ 全 ${r.cases.size} ケースに合格しました。"),
                d.nextId match
                  case Some(n) => a(cls := "btn accent", href := Main.problemHref(n), "次の問題へ ›")
                  case None    => a(cls := "btn accent", href := "#/", "問題一覧へ戻る")
              )
            else
              div(
                cls := "verdict ng",
                div(cls := "verdict-main", s"不正解: ${r.cases.size} ケース中 $passed ケース合格"),
                div(cls := "muted", "✘ のケースを開いて、期待する出力との違いを確認しましょう。")
              ),
            div(cls := "case-chips", r.cases.map(c => span(cls := (if c.passed then "chip-ok" else "chip-ng"), (if c.passed then "✔ " else "✘ ") + c.test.name))),
            compileView(r.compile, code, jumpBus),
            r.cases.zipWithIndex.map((c, i) => caseView(c, open = !c.passed && r.cases.take(i).forall(_.passed), jumpBus))
          )

  /** コンパイルエラー: 該当行の抜粋とヒント */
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
          else s"コンパイルエラー (${errors} 件) — プログラムを実行できませんでした"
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
      statusLine(e, rt),
      runtimeErrorView(e, rt, jumpBus),
      label("出力 (標準出力)"),
      pre(cls := "actual", if e.stdout.isEmpty then "(何も出力されていません)" else e.stdout),
      expected match
        case Some(t) if !e.timedOut =>
          if OutputCompare.matches(t.expected, e.stdout) then
            div(cls := "match ok", s"✔ ケース ${t.name} の期待する出力と一致しています。「提出」で全ケースを確かめましょう。")
          else
            div(cls := "match ng", s"✘ ケース ${t.name} の期待する出力と違います。", diffTable(t.expected, e.stdout))
        case _ => emptyNode,
      stderrView(e, rt)
    )

  private def statusLine(e: Execution, rt: Option[Hints.RuntimeError]): HtmlElement =
    div(
      cls := "exec-status",
      if e.timedOut then span(cls := "bad", "⏱ 時間切れ")
      else if e.exitCode != 0 then span(cls := "bad", rt.map(r => s"⚠ 実行時エラー (${r.shortName})").getOrElse(s"⚠ 異常終了 (終了コード ${e.exitCode})"))
      else span(cls := "good", "正常に終了しました"),
      span(cls := "time", s"${e.millis} ms"),
      if e.truncated then span(cls := "bad", "出力が長すぎるため途中までを表示しています") else emptyNode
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
    else div(label("標準エラー出力"), pre(cls := "stderr", e.stderr))

  private def caseView(c: CaseResult, open: Boolean, jumpBus: EventBus[Long]): HtmlElement =
    if c.passed then div(cls := "case ok", div(cls := "case-head", s"✔ ケース ${c.test.name} 合格"))
    else
      val e  = c.execution
      val rt = Hints.runtime(e.stderr)
      htmlTag("details")(
        cls := "case ng",
        htmlAttr("open", com.raquo.laminar.codecs.BooleanAsAttrPresenceCodec) := open,
        htmlTag("summary")(cls := "case-head", s"✘ ケース ${c.test.name} 不合格", span(cls := "case-reason", reason(c, rt))),
        if c.test.args.nonEmpty then div(cls := "tc-args", "コマンドライン引数: ", code(c.test.args.mkString(" "))) else emptyNode,
        if c.test.stdin.nonEmpty then div(label("入力"), pre(c.test.stdin)) else emptyNode,
        runtimeErrorView(e, rt, jumpBus),
        if e.timedOut then emptyNode else diffTable(c.test.expected, e.stdout),
        stderrView(e, rt)
      )

  private def reason(c: CaseResult, rt: Option[Hints.RuntimeError]): String =
    if c.execution.timedOut then "時間切れ"
    else if c.execution.exitCode != 0 then rt.map(r => s"実行時エラー: ${r.shortName}").getOrElse("異常終了")
    else "出力が違います"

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
            td(cls := "ln-col", (i + 1).toString, if ev != av then " ✘" else ""),
            td(ev.map(visible).getOrElse("(行なし)")),
            td(av.map(visible).getOrElse("(行なし)"))
          )
        }
      )
    )

  /** 空白の違いが見えるように、空行は明示する */
  private def visible(s: String): String = if s.isEmpty then "(空行)" else s
