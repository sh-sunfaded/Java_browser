---
title: シールクラスとパターンマッチング
level: 3
reference: 12-4. パターンマッチング / 12-6. シールクラス
---
図形を表すシールインタフェース `Shape` と、それを実装する 3 つのレコードを定義してください。

```java
sealed interface Shape permits Circle, Square, Rectangle {}
record Circle(double r) implements Shape {}
record Square(double side) implements Shape {}
record Rectangle(double w, double h) implements Shape {}
```

`static String describe(Shape s)` を作り、`instanceof` のパターンマッチング (`if (s instanceof Circle c)`) で図形ごとに次の文字列を返してください。面積は `%.2f` で表示します。

| 図形 | 文字列 |
| --- | --- |
| `Circle` | `円 (半径 r): 面積` |
| `Square` | `正方形 (一辺 side): 面積` |
| `Rectangle` | `長方形 (w x h): 面積`、ただし `w == h` なら末尾に ` ※正方形と同じ` を付ける |

`r` などの寸法は `%.1f` で表示します。

## 入力
`circle 半径` / `square 一辺` / `rect 幅 高さ` の行が並びます。
