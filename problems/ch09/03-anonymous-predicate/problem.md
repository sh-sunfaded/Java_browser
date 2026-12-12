---
title: 匿名クラスと Predicate
level: 3
reference: 9-4. 匿名クラス / 9-5. 関数型インタフェース / 9-6. ラムダ式
---
整数を読み込んで `ArrayList<Integer>` に入れ、`java.util.function.Predicate<Integer>` を使って次の 3 つを出力してください。

1. `偶数: ...` — 偶数だけ。`Predicate` を **匿名クラス** で実装する
2. `10以上: ...` — 10 以上の数だけ。`Predicate` を **ラムダ式** で実装する
3. `3の倍数を除去: ...` — `list.removeIf(ラムダ式)` で 3 の倍数を取り除いたリスト

数は空白区切りで出力し、該当がなければ `(なし)` と出力します。
`static String filter(List<Integer> list, Predicate<Integer> p)` のような共通メソッドを作ると便利です。
