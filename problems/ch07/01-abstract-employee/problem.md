---
title: 抽象クラスとオーバーライド (給与計算)
level: 2
reference: 7-2. クラスの継承 / 7-4. オーバーライド / 7-6. super / 7-8. 抽象クラス
---
抽象クラス `Employee` を継承して 3 種類の社員クラスを作り、給与を計算してください。

```java
abstract class Employee {
    protected String name;
    Employee(String name) { this.name = name; }
    abstract String role();   // 役職名
    abstract int salary();    // 給与 (円)
}
```

| 入力 | クラス | 役職名 | 給与 |
| --- | --- | --- | --- |
| `manager 名前 基本給` | `Manager` | 部長 | 基本給 + 50000 |
| `engineer 名前 基本給 残業時間` | `Engineer` | 技術者 | 基本給 + 残業時間 × 2000 |
| `part 名前 勤務時間` | `PartTimer` | パート | 勤務時間 × 1200 |

各サブクラスのコンストラクタでは `super(name)` を呼び出してください。

## 出力
社員ごとに `名前(役職名): 給与円` を、最後に `総額: 合計円` を出力します。
