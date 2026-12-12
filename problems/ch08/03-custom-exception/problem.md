---
title: 独自例外クラスと throws / throw
level: 3
reference: 8-5. 独自例外クラス / 8-9. throws / 8-10. throw
---
残高不足を表すチェック例外 `InsufficientBalanceException` を自作し、出金処理で使ってください。

- `InsufficientBalanceException` は `Exception` を継承する (チェック例外)
- `Wallet` クラスの `void pay(int amount) throws InsufficientBalanceException` は、
  - 残高が足りれば残高を減らし、`○円支払いました (残高 △円)` と出力する
  - 足りなければ `throw` で例外をスローする。メッセージは `残高が不足しています (残高: △円, 要求: ○円)`
- `main` では例外を `catch` して `エラー: メッセージ` と出力し、処理を続ける

## 入力
```
最初の残高
支払額1
支払額2
...
```
