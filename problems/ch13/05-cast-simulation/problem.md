---
title: 総合問題 (杖の詠唱シミュレーション)
level: 3
reference: 4-7. switch 文 / 5-4. ArrayListクラス / 7-4. オーバーライド / 7-6. super / 7-8. 抽象クラス / 8-7. 独自例外
---
`aoko_stick` の詠唱をシミュレートするプログラムを作ってください。
抽象クラス・オーバーライド・switch・例外処理・`List` を組み合わせる総合問題です。

### 1. 独自のチェック例外
`InvalidChargeException` (`Exception` を継承、メッセージを受け取るコンストラクタ) を作ります。

### 2. 抽象クラス `Mahoujin` (魔法陣エンティティ)

```java
abstract class Mahoujin {
    protected final int diameter;                 // 直径
    Mahoujin(int diameter) { this.diameter = diameter; }   // サブクラスから super で呼ぶ
    abstract String kind();                       // 種類名
    String describe() { return kind() + " 直径" + diameter; }
}
```

| 入力 | クラス | `kind()` | 備考 |
| --- | --- | --- | --- |
| `floor 直径` | `FloorMahoujin extends Mahoujin` | `床の魔法陣` | `describe()` はそのまま |
| `tilted 直径` | `TiltedMahoujin extends Mahoujin` | `上空の魔法陣` | `describe()` をオーバーライドして `上空の魔法陣 直径D (傾き30°)` にする |
| `beam 段階` | `BeamMahoujin extends Mahoujin` | `ビーム` | 直径は使わず `super(0)` で呼ぶ。`describe()` をオーバーライドして `ビーム 強化段階k` にする |

### 3. 魔法陣を作るメソッド
`static Mahoujin create(String kind, int value) throws InvalidChargeException` を作ります。

- `floor` / `tilted` で value が 1〜35 の範囲外なら `InvalidChargeException("直径は 1〜35 です (値)")`
- `beam` で value が 1 未満なら `InvalidChargeException("段階は 1 以上です (値)")`
- 上記以外の kind なら `InvalidChargeException("不明な魔法陣です: キー")`

### 4. main
1 行ずつ `種類 値` を読み、生成に成功した魔法陣を `List<Mahoujin>` に追加して `describe()` を出力します。

| 状況 | 出力 |
| --- | --- |
| 成功 | `describe()` の結果 |
| 値が整数でない (`NumberFormatException`) | `エラー: 値が数値ではありません (入力値)` |
| `InvalidChargeException` | `エラー: 例外のメッセージ` |

最後に `魔法陣: ○個` と、種類ごとの個数 `床: ○ / 上空: ○ / ビーム: ○` を出力します
(個数の判定には `instanceof` を使ってください)。

## 入力
`種類 値` の行が 1 行以上続きます (値は数値とは限りません)。

## 出力
1 行ごとの結果のあと、まとめを 2 行出力します。
