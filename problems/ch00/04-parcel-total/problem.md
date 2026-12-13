---
title: 総合問題 (宅配便の受付)
level: 3
reference: 7-4. オーバーライド / 7-6. super / 7-8. 抽象クラス / 7-9. インタフェース / 8-7. 独自例外
---
宅配便の受付プログラムを作ってください。試験範囲のすべて (インタフェース・ポリモーフィズム・抽象クラス・オーバーライド・例外処理) を使う総合問題です。

```java
interface Deliverable {
    int fee();          // 送料 (円)
    String label();     // 表示名
}
```

### 1. 例外クラス
チェック例外 `InvalidParcelException` (`Exception` を継承、メッセージを受け取るコンストラクタ) を作ります。

### 2. 抽象クラス `Parcel implements Deliverable`
| メンバ | 内容 |
| --- | --- |
| `protected final int weight` | 重さ (kg) |
| `Parcel(int weight, int maxWeight) throws InvalidParcelException` | 重さが 1 未満または `maxWeight` を超えるときは `InvalidParcelException("種類名は 1〜最大kg までです (重さkg)")` を投げる |
| `abstract String type()` | 種類名 |
| `public String label()` | `種類名 重さkg` を返す |

### 3. 具体的なクラス
| 入力 | クラス | 種類名 | 最大 | 送料 |
| --- | --- | --- | --- | --- |
| `normal 重さ` | `NormalParcel extends Parcel` | 通常便 | 30kg | 500 + 重さ × 100 |
| `cool 重さ` | `CoolParcel extends NormalParcel` | クール便 | 20kg | 通常便の送料 (`super.fee()`) + 300 |
| `express 重さ` | `ExpressParcel extends Parcel` | 速達便 | 10kg | 1500 (重さによらない) |

### 4. 荷物を作るメソッド
`static Deliverable create(String kind, int weight) throws InvalidParcelException` を作ります。種類が上記以外なら `InvalidParcelException("不明な種類です: 種類")` を投げます。

### 5. main
1 行ずつ `種類 重さ` を読みます。受け付けた荷物は `List<Deliverable>` に入れ、`label: 送料円` を出力します。

- 例外のときは `エラー: メッセージ` を出力して次の行へ進みます。
- 重さが整数でないとき (`NumberFormatException`) は `エラー: 重さが数値ではありません (入力値)` を出力します。

## 出力
1 行ごとの結果のあと、`受付: ○件 / 合計: ○円` を出力します。
