package javabrowser.client

import com.raquo.laminar.api.L.*
import org.scalajs.dom
import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future
import scala.util.{Failure, Success}

import javabrowser.shared.*

/** 問題画面: 左に問題文、右にエディタと実行結果 */
object ProblemPage:

  /** 下段パネルに表示する内容 */
  private enum Output:
    case Idle
    case Running(label: String)
    case Ran(res: RunResponse)
    case Submitted(res: SubmitResponse)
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
        case None              => div(cls := "loading", "読み込み中…")
        case Some(Left(error)) => div(cls := "error-box", s"問題を読み込めませんでした: $error")
        case Some(Right(d))    => loaded(d)
      }
    )

  private def loaded(d: ProblemDetail): HtmlElement =
    val code    = Var(Store.code(d.id).getOrElse(d.starterCode))
    val stdin   = Var(d.tests.headOption.map(_.stdin).getOrElse(""))
    val argLine = Var(d.tests.headOption.map(_.args.mkString(" ")).getOrElse(""))
    val output  = Var[Output](Output.Idle)
    val answer  = Var[Option[Either[String, Answer]]](None)
    val jumpBus = new EventBus[Long]

    def isRunning(o: Output) = o match
      case Output.Running(_) => true
      case _                 => false
    val busy = output.signal.map(isRunning)

    val errorLines: Signal[Set[Long]] = output.signal.map {
      case Output.Ran(r)       => errorLinesOf(r.compile)
      case Output.Submitted(r) => errorLinesOf(r.compile)
      case _                   => Set.empty
    }

    def run(): Unit =
      if !isRunning(output.now()) then
        output.set(Output.Running("コンパイル・実行中…"))
        val args = argLine.now().trim.split("\\s+").filter(_.nonEmpty).toList
        finish(Api.run(RunRequest(code.now(), stdin.now(), args)).map(Output.Ran(_)))

    def submit(): Unit =
      if !isRunning(output.now()) then
        output.set(Output.Running(s"テストケース ${d.tests.size} 件で採点中…"))
        finish(Api.submit(SubmitRequest(d.id, code.now())).map { r =>
          if r.accepted then Store.markSolved(d.id)
          Output.Submitted(r)
        })

    def finish(f: Future[Output]): Unit =
      f.onComplete {
        case Success(o) => output.set(o)
        case Failure(e) => output.set(Output.Failed(e.getMessage))
      }

    def reset(): Unit =
      if dom.window.confirm("エディタの内容を初期コードに戻しますか？ (書いたコードは消えます)") then
        code.set(d.starterCode)
        Store.clearCode(d.id)

    def showAnswer(): Unit =
      if answer.now().isEmpty && dom.window.confirm("模範解答を表示しますか？") then
        Api.answer(d.id).onComplete {
          case Success(a) => answer.set(Some(Right(a)))
          case Failure(e) => answer.set(Some(Left(e.getMessage)))
        }

    div(
      cls := "split",
      code.signal.changes.debounce(300) --> { c => Store.saveCode(d.id, c) },
      // 左: 問題文
      div(
        cls := "pane left",
        navLinks(d),
        div(cls := "meta", s"第${d.chapter}章 ${d.chapterTitle}", span(cls := "level", "★" * d.level)),
        h1(
          span(cls := "solved-badge", child.text <-- Store.solved.signal.map(s => if s.contains(d.id) then "✔ 正解済み" else "")),
          d.title
        ),
        if d.reference.nonEmpty then div(cls := "notes-ref", s"参考: ${d.reference}") else emptyNode,
        Markdown.render(d.description),
        h2("テストケース"),
        div(d.tests.map(testCaseView)),
        div(
          cls := "answer-area",
          child <-- answer.signal.map {
            case None =>
              button(cls := "btn subtle", "模範解答を見る", onClick --> { _ => showAnswer() })
            case Some(Left(e)) => div(cls := "error-box", e)
            case Some(Right(a)) =>
              div(
                h2("模範解答"),
                pre(cls := "code-block", a.code),
                button(
                  cls := "btn subtle",
                  "模範解答をエディタに読み込む",
                  onClick --> { _ =>
                    if dom.window.confirm("エディタの内容を模範解答で置き換えますか？") then code.set(a.code)
                  }
                ),
                if a.explanation.nonEmpty then div(h2("解説"), Markdown.render(a.explanation)) else emptyNode
              )
          }
        )
      ),
      // 右: エディタと結果
      div(
        cls := "pane right",
        div(
          cls := "toolbar",
          button(cls := "btn primary", "▶ 実行", title := "Ctrl+Enter", disabled <-- busy, onClick --> { _ => run() }),
          button(cls := "btn accent", "✔ 提出", title := "Ctrl+Shift+Enter", disabled <-- busy, onClick --> { _ => submit() }),
          span(cls := "spacer"),
          button(cls := "btn subtle", "初期コードに戻す", onClick --> { _ => reset() })
        ),
        CodeEditor(code, errorLines, jumpBus.events, () => run(), () => submit()),
        div(
          cls := "io",
          div(
            cls := "stdin-box",
            label("標準入力 (実行時)"),
            textArea(cls := "stdin", spellCheck := false, controlled(value <-- stdin, onInput.mapToValue --> stdin))
          ),
          div(
            cls := "args-box",
            label("コマンドライン引数 (空白区切り)"),
            input(typ := "text", cls := "args", controlled(value <-- argLine, onInput.mapToValue --> argLine))
          )
        ),
        div(cls := "output", child <-- output.signal.map(o => outputView(o, jumpBus)))
      )
    )

  private def errorLinesOf(c: CompileResult): Set[Long] =
    c.diagnostics.filter(_.kind == "error").map(_.line).toSet

  private def navLinks(d: ProblemDetail): HtmlElement =
    div(
      cls := "nav",
      a(href := "#/", "← 一覧"),
      span(cls := "spacer"),
      d.prevId.map(p => a(href := Main.problemHref(p), "‹ 前の問題")).getOrElse(emptyNode),
      d.nextId.map(n => a(href := Main.problemHref(n), "次の問題 ›")).getOrElse(emptyNode)
    )

  private def testCaseView(t: TestCase): HtmlElement =
    div(
      cls := "testcase",
      div(cls := "tc-name", s"ケース ${t.name}"),
      if t.args.nonEmpty then div(cls := "tc-args", "引数: ", code(t.args.mkString(" "))) else emptyNode,
      div(
        cls := "tc-grid",
        div(label("入力"), pre(if t.stdin.isEmpty then "(なし)" else t.stdin)),
        div(label("期待する出力"), pre(t.expected))
      )
    )

  private def outputView(o: Output, jumpBus: EventBus[Long]): HtmlElement =
    o match
      case Output.Idle =>
        div(cls := "hint", "「実行」で標準入力を与えて動かせます。「提出」で全テストケースを採点します。")
      case Output.Running(label) =>
        div(cls := "running", label)
      case Output.Failed(msg) =>
        div(cls := "error-box", s"通信エラー: $msg (サーバが起動しているか確認してください)")
      case Output.Ran(r) =>
        div(
          compileView(r.compile, jumpBus),
          r.execution.map(e => executionView(e, None)).getOrElse(emptyNode)
        )
      case Output.Submitted(r) =>
        if !r.compile.success then compileView(r.compile, jumpBus)
        else
          val passed = r.cases.count(_.passed)
          div(
            compileView(r.compile, jumpBus),
            div(
              cls := (if r.accepted then "verdict ok" else "verdict ng"),
              if r.accepted then s"正解！ 全 ${r.cases.size} ケースに合格しました。"
              else s"不正解: ${r.cases.size} ケース中 $passed ケース合格"
            ),
            r.cases.map(caseView)
          )

  private def compileView(c: CompileResult, jumpBus: EventBus[Long]): HtmlElement =
    if c.diagnostics.isEmpty then emptyDiv
    else
      div(
        cls := "diagnostics",
        div(cls := (if c.success then "diag-title warn" else "diag-title err"), if c.success then "コンパイル警告" else "コンパイルエラー"),
        c.diagnostics.map { d =>
          div(
            cls := s"diag ${d.kind}",
            if d.line > 0 then
              a(
                cls := "diag-pos",
                href := "#",
                s"${d.line} 行 ${d.column} 列",
                onClick.preventDefault --> { _ => jumpBus.emit(d.line) }
              )
            else emptyNode,
            pre(d.message)
          )
        }
      )

  private def emptyDiv: HtmlElement = div()

  private def executionView(e: Execution, expected: Option[String]): HtmlElement =
    div(
      cls := "execution",
      div(
        cls := "exec-status",
        if e.timedOut then span(cls := "bad", "時間切れ (無限ループの可能性があります)")
        else if e.exitCode != 0 then span(cls := "bad", s"終了コード ${e.exitCode} (例外で終了した可能性があります)")
        else span(cls := "good", "正常終了"),
        span(cls := "time", s"${e.millis} ms"),
        if e.truncated then span(cls := "bad", "出力が長すぎるため途中で打ち切りました") else emptyNode
      ),
      expected match
        case Some(exp) =>
          div(
            cls := "tc-grid",
            div(label("期待する出力"), pre(exp)),
            div(label("あなたの出力"), pre(cls := "actual", e.stdout))
          )
        case None => div(label("標準出力"), pre(cls := "actual", if e.stdout.isEmpty then "(出力なし)" else e.stdout))
      ,
      if e.stderr.nonEmpty then div(label("標準エラー出力"), pre(cls := "stderr", e.stderr)) else emptyNode
    )

  private def caseView(c: CaseResult): HtmlElement =
    div(
      cls := (if c.passed then "case ok" else "case ng"),
      div(cls := "case-head", if c.passed then s"✔ ケース ${c.test.name}" else s"✘ ケース ${c.test.name}"),
      if c.passed then emptyNode
      else
        div(
          if c.test.stdin.nonEmpty then div(label("入力"), pre(c.test.stdin)) else emptyNode,
          if c.test.args.nonEmpty then div(label("引数"), pre(c.test.args.mkString(" "))) else emptyNode,
          executionView(c.execution, Some(c.test.expected)),
          diffView(c.test.expected, c.execution.stdout)
        )
    )

  /** 最初に食い違った行を示す */
  private def diffView(expected: String, actual: String): HtmlElement =
    val e = OutputCompare.normalize(expected).split("\n", -1)
    val a = OutputCompare.normalize(actual).split("\n", -1)
    val firstDiff = (0 until e.length.max(a.length)).find(i => e.lift(i) != a.lift(i))
    firstDiff match
      case None => emptyDiv
      case Some(i) =>
        div(
          cls := "diff",
          s"${i + 1} 行目が違います: ",
          "期待 ", code(e.lift(i).getOrElse("(行なし)")),
          " / 実際 ", code(a.lift(i).getOrElse("(行なし)"))
        )
