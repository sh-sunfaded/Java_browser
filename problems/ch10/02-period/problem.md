---
title: 2 つの日付の間隔
level: 2
reference: 10-2. java.timeパッケージ / 10-4. LocalDateクラス
---
2 つの日付 `start` と `end` (`start` ≦ `end`) を読み込み、その間隔を出力してください。

```
期間: ○年○か月○日
日数: ○日
```

- 1 行目は `Period.between(start, end)` (または `start.until(end)`) の `getYears()` / `getMonths()` / `getDays()`
- 2 行目は `ChronoUnit.DAYS.between(start, end)`
