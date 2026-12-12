---
title: static 変数で通し番号
level: 2
reference: 6-3. 変数宣言 / 6-4. メソッド / 6-10. staticイニシャライザ
---
整理券を表す `Ticket` クラスを作ってください。

- `static int count`: これまでに発行した枚数 (クラスで 1 つだけ共有する)
- `int number`: その整理券の番号 (インスタンスごと)
- `String name`: 受け取った人の名前
- コンストラクタ `Ticket(String name)` で `count` を 1 増やし、その値を `number` にする
- `static int getCount()`: 発行枚数を返す

## 入力
名前が 1 行に 1 つずつ並びます。

## 出力
名前ごとに `No.番号 名前` を出力し、最後に `発行枚数: ○` を出力します。
