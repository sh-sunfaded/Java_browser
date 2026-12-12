---
title: try-catch で入力チェック
level: 1
reference: 8-6. try-catchブロック
---
1 行ずつ文字列を読み込み、整数に変換できれば `○ の2倍は △` を、変換できなければ `「○」は整数ではありません` を出力してください。

`Integer.parseInt` は変換できない文字列に対して `NumberFormatException` をスローします。これを `try-catch` で捕まえてください。

## 例
入力
```
21
abc
-4
```
出力
```
21 の2倍は 42
「abc」は整数ではありません
-4 の2倍は -8
```
