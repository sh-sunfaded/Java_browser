---
title: レコードクラス
level: 2
reference: 12-5. レコードクラス
---
商品データを表すレコードクラス `Item` を定義してください。

```java
record Item(String name, int price, int quantity) { ... }
```

- **コンパクトコンストラクタ** で、`price` または `quantity` が負なら `IllegalArgumentException` をスローする (メッセージは自由)
- 小計 (`price * quantity`) を返すインスタンスメソッド `int subtotal()` を追加する

## 入力
`名前 価格 数量` の行が並びます。

## 出力
- 正しいデータは、レコードの `toString()` の結果をそのまま出力する (例: `Item[name=りんご, price=120, quantity=3]`)
- 不正なデータは `不正なデータ: 名前` と出力する
- 最後に、正しいデータの小計の合計を `合計: ○円` と出力する
