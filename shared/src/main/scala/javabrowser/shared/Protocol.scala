package javabrowser.shared

import upickle.default.{ReadWriter, macroRW}

/** 章 (問題一覧のグループ) */
final case class ChapterInfo(
    number: Int,
    label: String,  // 見出しの章番号 (例: "第3章", "試験対策")
    prefix: String, // 問題番号の前置き (例: "3" → 3-1, 3-2 …)
    title: String,
    notes: String, // 参考にした教材ノートのファイル名
    problems: List[ProblemSummary]
)
object ChapterInfo:
  given ReadWriter[ChapterInfo] = macroRW

/** 一覧表示用の問題概要 */
final case class ProblemSummary(
    id: String, // 例: "ch03-02"
    chapter: Int,
    title: String,
    level: Int // 1〜3
)
object ProblemSummary:
  given ReadWriter[ProblemSummary] = macroRW

/** テストケース (標準入力・コマンドライン引数・期待する標準出力) */
final case class TestCase(
    name: String,
    stdin: String,
    args: List[String],
    expected: String
)
object TestCase:
  given ReadWriter[TestCase] = macroRW

/** 問題の詳細 */
final case class ProblemDetail(
    id: String,
    chapter: Int,
    chapterLabel: String, // 例: "第3章"
    chapterTitle: String,
    number: String, // 表示用の問題番号 (例: "3-2")
    title: String,
    level: Int,
    reference: String,   // 教材ノートの参照節 (例: "3-16. 算術演算子")
    description: String, // Markdown
    starterCode: String,
    tests: List[TestCase],
    prevId: Option[String],
    nextId: Option[String]
)
object ProblemDetail:
  given ReadWriter[ProblemDetail] = macroRW

/** 模範解答 */
final case class Answer(code: String, explanation: String)
object Answer:
  given ReadWriter[Answer] = macroRW

/** コンパイラの診断メッセージ。start / end はソース中の文字位置 (不明なら -1) */
final case class Diagnostic(kind: String, line: Long, column: Long, message: String, start: Long = -1, end: Long = -1)
object Diagnostic:
  given ReadWriter[Diagnostic] = macroRW

final case class CompileResult(success: Boolean, diagnostics: List[Diagnostic])
object CompileResult:
  given ReadWriter[CompileResult] = macroRW

/** 1 回の実行結果 */
final case class Execution(
    stdout: String,
    stderr: String,
    exitCode: Int,
    timedOut: Boolean,
    truncated: Boolean,
    millis: Long
)
object Execution:
  given ReadWriter[Execution] = macroRW

/** POST /api/run */
final case class RunRequest(code: String, stdin: String, args: List[String])
object RunRequest:
  given ReadWriter[RunRequest] = macroRW

final case class RunResponse(compile: CompileResult, execution: Option[Execution])
object RunResponse:
  given ReadWriter[RunResponse] = macroRW

/** POST /api/submit */
final case class SubmitRequest(problemId: String, code: String)
object SubmitRequest:
  given ReadWriter[SubmitRequest] = macroRW

final case class CaseResult(test: TestCase, passed: Boolean, execution: Execution)
object CaseResult:
  given ReadWriter[CaseResult] = macroRW

final case class SubmitResponse(compile: CompileResult, cases: List[CaseResult]):
  def accepted: Boolean = compile.success && cases.nonEmpty && cases.forall(_.passed)
object SubmitResponse:
  given ReadWriter[SubmitResponse] = macroRW

/** POST /api/check (入力中のエラー検査。コンパイルだけで実行はしない) */
final case class CheckRequest(code: String)
object CheckRequest:
  given ReadWriter[CheckRequest] = macroRW

// ------------------------------------------------------------------ デバッガ

/** POST /api/debug/start */
final case class DebugStartRequest(code: String, stdin: String, args: List[String], breakpoints: List[Int])
object DebugStartRequest:
  given ReadWriter[DebugStartRequest] = macroRW

/** POST /api/debug/{sessionId}
  *
  * action: continue / stepOver / stepInto / stepOut / pause / stop / wait (状態が変わるまで待つだけ)
  */
final case class DebugCommand(action: String, breakpoints: List[Int])
object DebugCommand:
  given ReadWriter[DebugCommand] = macroRW

final case class DebugVariable(name: String, typeName: String, value: String)
object DebugVariable:
  given ReadWriter[DebugVariable] = macroRW

/** 呼び出し履歴の 1 段 (解答者のクラスのものだけ) */
final case class DebugFrame(method: String, line: Int, variables: List[DebugVariable])
object DebugFrame:
  given ReadWriter[DebugFrame] = macroRW

/** デバッグ中のプログラムの状態
  *
  * status: compileError / running / paused / terminated
  */
final case class DebugState(
    sessionId: String,
    status: String,
    compile: CompileResult,
    line: Int,     // 一時停止している行 (なければ -1)
    reason: String, // 一時停止の理由 (例: "ブレークポイント")
    frames: List[DebugFrame],
    stdout: String,
    stderr: String,
    exitCode: Option[Int],
    truncated: Boolean
)
object DebugState:
  given ReadWriter[DebugState] = macroRW

final case class ErrorResponse(error: String)
object ErrorResponse:
  given ReadWriter[ErrorResponse] = macroRW

/** 出力の比較規則 (サーバの採点と画面の差分表示で共通) */
object OutputCompare:
  /** 改行コードを LF に統一し、各行末の空白と末尾の空行を取り除く */
  def normalize(s: String): String =
    s.replace("\r\n", "\n")
      .replace('\r', '\n')
      .split("\n", -1)
      .map(_.replaceAll("[ \\t]+$", ""))
      .mkString("\n")
      .replaceAll("\n+$", "")

  def matches(expected: String, actual: String): Boolean =
    normalize(expected) == normalize(actual)
