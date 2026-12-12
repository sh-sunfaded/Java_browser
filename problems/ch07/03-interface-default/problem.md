---
title: インタフェースの default メソッド
level: 2
reference: 7-9. インタフェース
---
割引を表すインタフェース `Discount` を実装した 3 つのクラスを作り、ある価格にそれぞれの割引を適用した結果を表示してください。

```java
interface Discount {
    int apply(int price);              // 割引後の価格
    default String label() {           // 表示名 (必要ならオーバーライド)
        return "割引";
    }
}
```

| 入力 | クラス | `label()` | `apply(price)` |
| --- | --- | --- | --- |
| `none` | `NoDiscount` | `割引` (default のまま) | `price` |
| `percent p` | `PercentOff` | `p%引き` | `price * (100 - p) / 100` (整数演算) |
| `fixed y` | `FixedOff` | `y円引き` | `price - y` (ただし 0 未満なら 0) |

## 入力
```
価格
割引1
割引2
...
```

## 出力
割引ごとに `ラベル: 価格円 → 割引後円` を出力します。
