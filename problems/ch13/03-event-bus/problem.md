---
title: Mod イベントバス (インタフェースとポリモーフィズム)
level: 2
reference: 2-7. インタフェースとポリモーフィズム / 7-12. オブジェクト参照型の型変換 / 7-13. オブジェクト参照型のキャスト
---
Forge mod では `modBus.addListener(...)` でイベントリスナーを登録し、イベントを post すると
登録されたリスナーが順に呼ばれます (hoshi_mod の `HoshiMod` コンストラクタ参照)。
ミニ版のイベントバスを作ってください。

### 1. イベント
`interface ModEvent { String name(); }` を実装した次の 2 クラスを作ります。

| 入力の種類 | クラス | `name()` の返り値 |
| --- | --- | --- |
| `items` | `RegisterItemsEvent` | `アイテム登録イベント` |
| `creative` | `AddCreativeTabEvent` | `クリエイティブタブ追加イベント` |

### 2. リスナー
`interface ModEventListener { void onEvent(ModEvent event); }` を実装した次の 2 クラスを作ります。

| クラス | `onEvent` の動作 |
| --- | --- |
| `HoshiModListener` | 常に `HoshiModリスナー: <イベント名>` を出力する |
| `ClientListener` | イベントが `AddCreativeTabEvent` のときだけ `クライアントリスナー: <イベント名>` を出力し、それ以外は `クライアントリスナー: スキップ (<イベント名>)` を出力する (`instanceof` で判定) |

### 3. EventBus クラス

| メンバ | 内容 |
| --- | --- |
| `List<ModEventListener> listeners` | 登録されたリスナーのリスト |
| `void addListener(ModEventListener l)` | リストの末尾に追加する |
| `void post(ModEvent e)` | リスナーを登録順に回し、それぞれの `onEvent(e)` を呼ぶ |

### 4. main
バスを 1 つ作り、`HoshiModListener` → `ClientListener` の順に `addListener` します。
入力の種類ごとにイベントを作って `post` してください。イベントを保持する変数の型は `ModEvent` にします。

## 入力
```
件数 n
種類1
...
種類n
```
種類は `items` か `creative` です。

## 出力
イベントごとにリスナーの出力が続きます (1 イベントにつき 2 行、登録順)。
