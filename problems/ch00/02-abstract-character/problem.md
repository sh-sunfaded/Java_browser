---
title: 抽象クラスとオーバーライド (パーティー)
level: 2
reference: 7-4. オーバーライド / 7-6. super / 7-8. 抽象クラス
---
ゲームのキャラクターを表す抽象クラス `Character` を継承して 3 つの職業クラスを作ってください。

```java
abstract class Character {
    private final String name;
    Character(String name) { this.name = name; }
    String getName() { return name; }

    abstract String job();      // 職業名
    abstract int power();       // 行動の強さ

    String action() { return "攻撃"; }   // 行動名 (必要なら上書きする)
    boolean heals() { return false; }    // 回復役なら true

    @Override
    public String toString() { return job() + "「" + name + "」"; }
}
```

| 入力 | クラス | 職業名 | `power()` | `action()` | `heals()` |
| --- | --- | --- | --- | --- | --- |
| `warrior 名前 力` | `Warrior` | 戦士 | 力 × 2 | 攻撃 (そのまま) | false |
| `mage 名前 魔力` | `Mage` | 魔法使い | 魔力 × 3 | 魔法 | false |
| `healer 名前 回復力` | `Healer` | 僧侶 | 回復力 | 回復 | true |

- 各クラスのコンストラクタでは `super(name)` を呼び出してください。
- オーバーライドするメソッドには `@Override` を付けてください。

## 入力
```
人数 n
職業 名前 数値   (n 行)
```

## 出力
キャラクターごとに `キャラクター(toString)の行動名: 強さ` を出力し、最後に
`ダメージ合計: 回復役以外の強さの合計` と `回復合計: 回復役の強さの合計` を出力します。
