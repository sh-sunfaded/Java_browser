---
title: LocalTime で予定表
level: 2
reference: 10-3. LocalTimeクラス
---
開始時刻と、所要時間 (分) と予定名の組を読み込み、予定を順番に詰めて並べた時刻表を作ってください。

- 時刻は `LocalTime.parse("09:30")` で読み込み、`plusMinutes` で進めます
- 表示は `DateTimeFormatter.ofPattern("HH:mm")` を使います
- 日付をまたぐと `00:10` のように 0 時に戻ります (`LocalTime` の仕様どおりでかまいません)

## 入力
```
開始時刻
所要時間(分) 予定名
...
```

## 出力
予定ごとに `開始-終了 予定名`、最後に `終了: 時刻` を出力します。
