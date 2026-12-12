package javabrowser.client

/** エラーメッセージを初学者向けの説明に言い換える */
object Hints:

  /** javac の (日本語) メッセージに含まれる語句 → ヒント */
  private val compileHints: List[(String, String)] = List(
    "シンボルを見つけられません" ->
      "変数名・メソッド名・クラス名のつづりや大文字・小文字を確認しましょう。宣言前に使っていないか、必要な import 文 (例: import java.util.Scanner;) があるかも確認します。",
    "';'がありません" -> "文の終わりにセミコロン ; が必要です。指している位置の直前を確認しましょう。",
    "')'がありません" -> "括弧 ( ) の対応が取れていません。閉じ括弧 ) が足りない可能性があります。",
    "構文解析中にファイルの終わりに移りました" ->
      "波括弧 { } の対応が取れていません。閉じ括弧 } が足りない可能性があります。",
    "型の開始が不正です" -> "メソッドの外に文を書いていないか、{ } の位置がずれていないか確認しましょう。",
    "式の開始が不正です" -> "書きかけの式や、余分な記号がないか確認しましょう。",
    "不適合な型" -> "代入しようとしている値の型と、変数・引数・戻り値の型が合っていません。必要ならキャストや変換 (Integer.parseInt など) を使います。",
    "精度が失われる可能性" -> "大きい型から小さい型 (例: double → int) へは、明示的なキャスト (int) が必要です。",
    "で宣言する必要があります" -> "public なクラスの名前はファイル名と同じ Main にしてください。他のクラスには public を付けません。",
    "return文が指定されていません" -> "戻り値のあるメソッドは、すべての場合で return 文が必要です。",
    "到達できない文" -> "break / return / continue の後ろなど、決して実行されない位置に文があります。",
    "は報告されません" -> "チェック例外は try-catch で捕まえるか、メソッドに throws 宣言を付ける必要があります。",
    "初期化されていない可能性があります" -> "ローカル変数は、使う前に必ず値を代入しておく必要があります。",
    "既に定義されています" -> "同じ名前の変数・メソッド・クラスが 2 回宣言されています。",
    "staticでない" -> "static メソッド (main など) からは、インスタンスのフィールドやメソッドを直接使えません。new でインスタンスを作るか、static を付けます。",
    "抽象であり、インスタンスを生成することはできません" -> "抽象クラスやインタフェースは new できません。実装したクラスを new します。",
    "抽象メソッド" -> "インタフェースや抽象クラスの抽象メソッドを、すべてオーバーライドする必要があります。",
    "弱いアクセス権限" -> "インタフェースのメソッドを実装するときは public を付ける必要があります。",
    "privateアクセスを行います" -> "private なメンバは、そのクラスの外からは使えません。",
    "値を代入することはできません" -> "final の変数には値を再代入できません。",
    "互換性のない型" -> "型が合っていません。メソッドの戻り値や比較している値の型を確認しましょう。",
    "引数の数が異なります" -> "メソッドやコンストラクタに渡している引数の数・型が、定義と合っていません。",
    "適用できません" -> "メソッドやコンストラクタに渡している引数の数・型が、定義と合っていません。",
    "文ではありません" -> "値だけを書いた行など、文として成り立っていない部分があります。"
  )

  def compile(message: String): Option[String] =
    compileHints.collectFirst { case (k, v) if message.contains(k) => v }

  /** 実行時例外 (標準エラー出力から読み取ったもの) */
  final case class RuntimeError(exception: String, detail: String, line: Option[Long]):
    def shortName: String = exception.split('.').last

  private val ExceptionLine = """Exception in thread "main" ([\w.$]+)(?::\s*(.*))?""".r.unanchored
  private val AtMain        = """at [\w.$<>]+\(Main\.java:(\d+)\)""".r.unanchored

  def runtime(stderr: String): Option[RuntimeError] =
    stderr match
      case ExceptionLine(name, detail) =>
        val line = AtMain.findFirstMatchIn(stderr).map(_.group(1).toLong)
        Some(RuntimeError(name, Option(detail).getOrElse("").trim, line))
      case _ => None

  private val runtimeHints: Map[String, String] = Map(
    "ArithmeticException"             -> "整数を 0 で割ろうとしました。",
    "ArrayIndexOutOfBoundsException"  -> "配列の範囲外の添字を使いました。添字は 0 から 配列.length - 1 までです。",
    "StringIndexOutOfBoundsException" -> "文字列の範囲外の位置を指定しました。位置は 0 から 文字列.length() - 1 までです。",
    "IndexOutOfBoundsException"       -> "リストの範囲外の位置を指定しました。位置は 0 から size() - 1 までです。",
    "NullPointerException"            -> "null (何も指していない参照) のメソッドやフィールドを使おうとしました。変数に new したオブジェクトが入っているか確認しましょう。",
    "NumberFormatException"           -> "数値に変換できない文字列を Integer.parseInt などに渡しました。",
    "InputMismatchException"          -> "入力の形式と読み込み方が合っていません。例: 文字列の入力を nextInt() で読もうとしています。",
    "NoSuchElementException"          -> "入力がもう無いのに読み込もうとしました。標準入力の欄に入力が入っているか、読み込む回数が多すぎないか確認しましょう。",
    "ClassCastException"              -> "実際の型と違う型にキャストしました。instanceof で型を確かめてからキャストしましょう。",
    "IllegalArgumentException"        -> "メソッドに不正な引数が渡されました。",
    "IllegalStateException"           -> "オブジェクトが、その操作をできない状態です。",
    "DateTimeParseException"          -> "日付・時刻の文字列を解析できませんでした。形式 (例: 2024-01-31、09:30) を確認しましょう。",
    "DateTimeException"               -> "存在しない日付・時刻 (例: 2 月 30 日、25 時) を作ろうとしました。",
    "StackOverflowError"              -> "メソッドの呼び出しが深くなりすぎました。終わらない再帰呼び出しになっていないか確認しましょう。",
    "OutOfMemoryError"                -> "メモリが足りなくなりました。リストや配列に要素を追加し続けていないか確認しましょう。"
  )

  def runtimeHint(e: RuntimeError): Option[String] = runtimeHints.get(e.shortName)

  val timeout: String =
    "制限時間内に終わりませんでした。無限ループになっていないか、ループの終了条件を確認しましょう。"
