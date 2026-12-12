---
title: カプセル化 (銀行口座)
level: 2
reference: 2-6. カプセル化
---
残高を外部から直接書き換えられないようにした `BankAccount` クラスを作り、命令を順に処理してください。

- 残高 `balance` は `private` にし、外部からは次のメソッドだけで操作します。
  - `deposit(int amount)`: 入金。`amount` が 0 以下なら `入金額が不正です` と表示し、残高は変えない
  - `withdraw(int amount)`: 出金。`amount` が 0 以下なら `出金額が不正です`、残高より多ければ `残高不足です` と表示し、残高は変えない
  - `getBalance()`: 残高を返す
- 命令 `balance` では `残高: ○円` と表示します。

## 入力
1 行に 1 つの命令が続きます (入力の終わりまで)。
```
deposit 金額
withdraw 金額
balance
```

## 出力
エラーメッセージと `balance` 命令の結果を出力します。
