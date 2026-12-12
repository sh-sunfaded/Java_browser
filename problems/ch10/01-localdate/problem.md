---
title: LocalDate で日付計算
level: 1
reference: 10-4. LocalDateクラス
---
`yyyy-MM-dd` 形式の日付を 1 つ読み込み、`LocalDate.parse` で `LocalDate` にして次の 4 行を出力してください。

```
翌日: yyyy-MM-dd
1か月後: yyyy-MM-dd
曜日: ○曜日
うるう年です  または  うるう年ではありません
```

曜日は `getDayOfWeek()` の値を、`switch` などで `月`〜`日` に変換してください (`getDisplayName` を使ってもかまいません)。
`LocalDate` は不変なので、`plusDays` は新しいオブジェクトを返します。
