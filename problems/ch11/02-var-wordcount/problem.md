---
title: var による型推論
level: 2
reference: 11-3. ローカル変数の型推論
---
英文を読み込み、単語ごとの出現回数を数えて辞書順に出力してください。単語はすべて小文字に変換してから数えます。

ローカル変数はできるだけ `var` で宣言してみましょう。

```java
var counts = new TreeMap<String, Integer>(); // キーの辞書順に並ぶ Map
```

- 回数を 1 増やすには `counts.put(w, counts.getOrDefault(w, 0) + 1);` が使えます
- 出力は `単語: 回数` の形式です
