---
title: インタフェースとポリモーフィズム (支払い方法)
level: 2
reference: 2-7. インタフェースとポリモーフィズム / 7-9. インタフェース / default メソッド
---
支払い方法を表すインタフェース `Payment` を実装した 3 つのクラスを作り、支払い金額を計算してください。

```java
interface Payment {
    String name();          // 支払い方法の名前
    int fee(int amount);    // 手数料 (円)
    default int total(int amount) {   // 支払総額 (変更しない)
        return amount + fee(amount);
    }
}
```

| 入力の種類 | クラス | 名前 | 手数料 |
| --- | --- | --- | --- |
| `cash` | `Cash` | 現金 | 0 円 |
| `card` | `CreditCard` | クレジットカード | 金額の 3% (`amount * 3 / 100`、端数切り捨て) |
| `conv` | `Convenience` | コンビニ払い | 金額が 10000 円未満なら 200 円、10000 円以上なら 0 円 |

- 種類の文字列から `Payment` 型のインスタンスを返す `static Payment create(String kind)` メソッドを作ってください。
- `main` では具体的なクラス名を使わず、`Payment` 型の変数だけで `name()` / `fee()` / `total()` を呼び出してください。

## 入力
```
件数 n
種類1 金額1
…
種類n 金額n
```

## 出力
1 件ごとに `名前: 金額円 + 手数料 手数料円 = 総額円` を出力し、最後に `合計: 総額の合計円` を出力します。
