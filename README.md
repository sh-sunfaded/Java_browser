# Java 問題集 (Java_browser)

ブラウザのエディタで Java のコードを書き、**手元の PC の JDK でコンパイル・実行して採点する** 問題集です。
問題は [java_work](https://github.com/SAK-Game-Development-Department/java_work) の `教材ノート/` (Java Silver SE 11 / SE 17 対策ノート) の章立てに沿って作成したオリジナル問題で、第 2 章〜第 12 章の 38 問を収録しています。


## 必要なもの

- **JDK 17 以上** (JRE ではなく `javac` を含む JDK。コンパイラ API を使います)
- [sbt](https://www.scala-sbt.org/) 1.x

## 起動

```sh
sbt server/run
```

起動後、ブラウザで <http://localhost:8080/> を開きます。ポートや問題ディレクトリは引数で変えられます。

```sh
sbt "server/run --port 9000 --problems problems"
```

> サーバは `127.0.0.1` だけで待ち受けます。入力されたコードをそのまま実行するため、外部に公開しないでください。

## 使い方

1. 一覧から問題を選ぶ
2. 右側のエディタで `Main` クラスを完成させる (書いたコードはブラウザの localStorage に自動保存)
3. **▶ 実行** (Ctrl+Enter): 「標準入力」「コマンドライン引数」欄の内容で 1 回実行
4. **✔ 提出** (Ctrl+Shift+Enter): 問題のテストケースをすべて実行して採点
5. 行き詰まったら「模範解答を見る」で解答と解説を表示

画面はわかりやすさを重視しています。

- 一覧: 使い方の 3 ステップ、全体と章ごとの進捗バー、「続きから始める」ボタン、問題ごとの状態 (未着手 / 挑戦中 / 正解)
- 問題文: 「問題」「テストケース」「解説・模範解答」のタブ。テストケースはワンクリックでその入力のまま実行できる
- コンパイルエラー: 該当行の抜粋と位置 (^)、よくあるエラーの 💡 ヒント、「○行目へ移動」リンク
- 実行時エラー: 例外名・発生行・原因のヒント (0 除算、配列の範囲外、入力の読み込み過ぎなど)
- 採点結果: ケースごとの合否、期待する出力とあなたの出力を 1 行ずつ並べた比較表、正解時の「次の問題へ」ボタン

エディタは Tab / Shift+Tab で字下げ、Enter で前の行の字下げを引き継ぎます。

採点では、改行コードの違い・行末の空白・末尾の空行は無視して標準出力を比較します。
実行は `javac --release 17` でコンパイルし、別プロセスの JVM で 1 ケースあたり 5 秒の制限時間・出力 64KB までで動かします。

## 構成

保守しやすさを優先し、依存ライブラリを最小限にしています。

| ディレクトリ | 内容 | 主な依存 |
| --- | --- | --- |
| `shared/` | サーバとブラウザで共有するデータ型・JSON 変換・出力比較 (JVM / JS 両対応) | upickle |
| `server/` | HTTP サーバ (JDK 標準の `com.sun.net.httpserver`)、`javax.tools` によるコンパイル、子プロセスでの実行と採点 | なし (JDK のみ) |
| `client/` | 画面 (Scala.js + Laminar)。エディタは `textarea` ベースの自作 | Laminar, scalajs-dom |
| `problems/` | 問題データ | — |

`sbt server/run` を実行すると、`client` の Scala.js 出力 (`fullLinkJS`) が自動でサーバのリソース `public/js/main.js` にコピーされます。

### API

| メソッド | パス | 内容 |
| --- | --- | --- |
| GET | `/api/chapters` | 章と問題の一覧 |
| GET | `/api/problems/{id}` | 問題の詳細 (問題文・初期コード・テストケース) |
| GET | `/api/problems/{id}/answer` | 模範解答と解説 |
| POST | `/api/run` | `{code, stdin, args}` をコンパイルして 1 回実行 |
| POST | `/api/submit` | `{problemId, code}` を全テストケースで採点 |

## 問題の追加

問題は `problems/` 以下のファイルだけで定義します (サーバの再起動で反映)。

```
problems/
  ch03/                     章 (ch + 2 桁の章番号)
    chapter.md              front matter: title (章名) / notes (参照する教材ノート)
    02-arithmetic/          問題 (2 桁の番号-英数字の名前)。ID は ch03-02-arithmetic
      problem.md            front matter: title / level (1〜3) / reference + 問題文 (Markdown)
      Main.java             エディタの初期コード (コンパイルできる状態にしておく)
      Answer.java           模範解答
      explanation.md        解説 (任意)
      tests/01.in           標準入力
      tests/01.out          期待する標準出力
      tests/01.args         コマンドライン引数 (任意・1 行に 1 つ)
```

問題文の Markdown は、見出し・段落・コードブロック・箇条書き・表・引用・`インラインコード`・**強調** に対応しています。

追加・修正したら、次のコマンドで **すべての模範解答がテストに合格し、初期コードがコンパイルできること** を確認できます。

```sh
sbt server/test
```

## 問題一覧

| 章 | 問題 |
| --- | --- |
| 第2章 オブジェクト指向 | クラスとインスタンス / カプセル化 (銀行口座) / インタフェースとポリモーフィズム |
| 第3章 Java基礎 | はじめてのプログラム / 算術演算子 / 整数リテラルと基数 / String と StringBuilder |
| 第4章 Javaアルゴリズム | FizzBuzz / switch 文で成績判定 / 九九の表 / while 文と continue / ラベル付き continue で素数 |
| 第5章 配列 | 配列の集計 / 2 次元配列 (行列の転置) / ArrayList で重複を除く / コマンドライン引数 |
| 第6章 クラス定義 | コンストラクタのオーバーロードと this() / static 変数で通し番号 / 基本データ型と参照型の受け渡し |
| 第7章 継承、ポリモフィズム | 抽象クラスとオーバーライド / オーバーロードとラッパークラス / インタフェースの default メソッド / 参照型のキャストと instanceof |
| 第8章 例外処理 | try-catch で入力チェック / 複数の catch と finally / 独自例外クラスと throws / throw |
| 第9章 ラムダ式 | 関数型インタフェースとラムダ式 / ラムダ式で並べ替え / 匿名クラスと Predicate |
| 第10章 Java 8 のAPI | LocalDate で日付計算 / 2 つの日付の間隔 / LocalTime で予定表 |
| 第11章 Java 11 追加内容 | 可変長引数 / var による型推論 |
| 第12章 Java 17 追加内容 | switch 式 / レコードクラス / シールクラスとパターンマッチング / テキストブロック |
