---
title: オーバーロードとラッパークラス
level: 2
reference: 7-3. オーバーロード / 7-14. ラッパークラス / 7-15. 文字列型のキャスト
---
引数の型だけが異なる 4 つの `describe` メソッド (オーバーロード) を定義し、入力された各単語を適切な型に変換して呼び分けてください。

| 単語の形 | 変換 | 呼ぶメソッド | 出力 |
| --- | --- | --- | --- |
| 整数 (例 `42`, `-7`) | `Integer.parseInt` | `describe(int)` | `int: 42 (2倍は84)` |
| 小数点を含む数 (例 `2.5`) | `Double.parseDouble` | `describe(double)` | `double: 2.5 (半分は1.25)` |
| `true` または `false` | `Boolean.parseBoolean` | `describe(boolean)` | `boolean: true (否定はfalse)` |
| それ以外 | そのまま | `describe(String)` | `String: abc (長さ3)` |

整数かどうかの判定には、正規表現 `word.matches("-?\\d+")`、小数は `word.matches("-?\\d+\\.\\d+")` が使えます。

## 入力
空白区切りの単語が並びます。
