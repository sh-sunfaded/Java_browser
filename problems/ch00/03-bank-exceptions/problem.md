---
title: 例外処理 (銀行口座)
level: 2
reference: 8-2. try-catch / 8-4. finally / 8-6. throws / 8-7. 独自例外
---
銀行口座の入出金を処理するプログラムを、例外処理を使って作ってください。

### 1. 例外クラス
**独自のチェック例外** `InsufficientBalanceException` を作ります (`Exception` を継承し、メッセージを受け取るコンストラクタを持つ)。
### 2. Account クラス
次のメソッドを作ります。

| メソッド | 内容 |
| --- | --- |
| `void deposit(int amount)` | 入金する。`amount` が 0 以下なら `IllegalArgumentException("金額は1円以上にしてください")` を投げる |
| `void withdraw(int amount) throws InsufficientBalanceException` | 出金する。`amount` が 0 以下なら上と同じ `IllegalArgumentException`、残高より多ければ `InsufficientBalanceException("残高不足です (残高 ○円)")` を投げる |
| `int getBalance()` | 残高を返す |

### 3. main
1 行ずつ `命令 金額` を読み、`try-catch-finally` で処理します。

| 状況 | 出力 |
| --- | --- |
| 成功 | `残高: ○円` |
| 金額が整数でない (`Integer.parseInt` が `NumberFormatException` を投げる) | `エラー: 金額が数値ではありません (入力値)` |
| `IllegalArgumentException` / `InsufficientBalanceException` | `エラー: 例外のメッセージ` |
| 命令が `deposit` / `withdraw` 以外 | `IllegalArgumentException("不明な命令です: 命令")` を投げて、上と同様に表示 |

処理した行数は **`finally` ブロックで** 数えてください。最初の残高は 0 円です。

## 入力
`命令 金額` の行が 1 行以上続きます (金額は数値とは限りません)。

## 出力
1 行ごとの結果のあと、`最終残高: ○円` と `処理件数: ○件` を出力します。
