---
title: 関数型インタフェースとラムダ式
level: 2
reference: 9-5. 関数型インタフェース / 9-6. ラムダ式
---
2 つの整数を受け取って整数を返す関数型インタフェース `Operation` を使い、演算子ごとの処理をラムダ式で書いてください。

```java
@FunctionalInterface
interface Operation {
    int apply(int a, int b);
}
```

| 演算子 | 処理 |
| --- | --- |
| `+` | 和 |
| `-` | 差 |
| `*` | 積 |
| `max` | 大きい方 |
| `pow` | `a` の `b` 乗 (`b` は 0 以上) |

`static Operation find(String op)` で演算子に対応するラムダ式を返し、未対応の演算子なら `null` を返してください。

## 入力
`a 演算子 b` の形の行が並びます。

## 出力
`a 演算子 b = 結果`、未対応の演算子なら `未対応の演算子: 演算子` を出力します。
