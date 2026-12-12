---
title: 基本データ型と参照型の受け渡し
level: 2
reference: 6-13. 基本データ型と参照型の違い
---
次の 2 つの `static` メソッドを完成させてください。

- `static void addOne(int x)`: 引数 `x` に 1 を加える
- `static void addOneAll(int[] a)`: 配列 `a` のすべての要素に 1 を加える

`main` は完成しています。`addOne` は呼び出し元の変数を変えられないのに、`addOneAll` は呼び出し元の配列の中身を変えられることを、出力で確かめましょう。

## 入力
```
n
a1 a2 ... an
```

## 出力 (例: 入力 `3` / `1 2 3`)
```
addOne 前: 1
addOne 後: 1
addOneAll 前: [1, 2, 3]
addOneAll 後: [2, 3, 4]
```
