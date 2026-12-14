---
title: mod コンフィグの検証 (独自例外と try-catch-finally)
level: 2
reference: 8-2. try-catch / 8-4. finally / 8-6. throws / 8-7. 独自例外
---
架空の mod「hoshi_mod」の設定 (コンフィグ。Forge では ForgeConfigSpec で検証される値に相当します) を読み込んで検証するプログラムを、
例外処理を使って作ってください。

### 1. 独自のチェック例外
`InvalidConfigException` を作ります (`Exception` を継承し、メッセージを受け取るコンストラクタを持つ)。

### 2. ModConfig クラス

| メソッド | 内容 |
| --- | --- |
| `void set(String key, String value) throws InvalidConfigException` | 下の表の検証を行う |
| `int getLookRange()` | `lookRange` を返す (初期値 64。`HoshiWandItem.LOOK_RANGE` に相当) |
| `int getBeamStartTick()` | `beamStartTick` を返す (初期値 40。`BEAM_STAGE_START` に相当) |
| `boolean isDebugItem()` | `debugItem` を返す (初期値 false) |

`set` の検証:

| キー | 変換 | 範囲外・不正なときに投げる例外 |
| --- | --- | --- |
| `look_range` | int (`Integer.parseInt`) | 1〜100 以外なら `InvalidConfigException("look_range は 1〜100 です (値)")` |
| `beam_start` | int (`Integer.parseInt`) | 1〜72000 以外なら `InvalidConfigException("beam_start は 1〜72000 です (値)")` |
| `debug_item` | `"true"` / `"false"` | それ以外なら `InvalidConfigException("debug_item は true か false です (値)")` |
| 上記以外 | — | `InvalidConfigException("不明なキーです: キー")` |

`Integer.parseInt` が投げる `NumberFormatException` は catch せず、そのまま呼び出し元へ伝えます。

### 3. main
1 行ずつ `キー 値` を読み、`try-catch-finally` で処理します。

| 状況 | 出力 |
| --- | --- |
| 成功 | `設定: キー = 値` |
| `NumberFormatException` | `エラー: 値が数値ではありません (値)` |
| `InvalidConfigException` | `エラー: 例外のメッセージ` |

処理した行数は **`finally` ブロックで** 数えます。最後に
`設定: look_range=○ beam_start=○ debug_item=○` と `処理件数: ○件` を出力します。

## 入力
`キー 値` の行が 1 行以上続きます (値は数値とは限りません)。

## 出力
1 行ごとの結果のあと、まとめを 2 行出力します。
