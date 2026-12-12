---
title: 複数の catch と finally
level: 2
reference: 8-7. finallyブロック / 8-8. 複数のcatchブロック
---
配列 `int[] data = {10, 20, 30, 40, 50};` があります。
入力の各行の 2 つの整数 `i d` について `data[i] / d` を計算して出力してください。

- 結果が求まれば `data[i] / d = 結果`
- `i` が範囲外 (`ArrayIndexOutOfBoundsException`) なら `添字 i は範囲外です`
- `d` が 0 (`ArithmeticException`) なら `0 で割ることはできません`
- どの場合でも、最後に `finally` ブロックで `-- (i, d) 終了` を出力する

## 例
入力 `1 4` のとき
```
data[1] / 4 = 5
-- (1, 4) 終了
```
