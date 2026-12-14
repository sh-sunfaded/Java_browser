---
title: レジストリ登録と Mod の ID (ResourceLocation)
level: 1
reference: 2-4. クラス / 2-5. インスタンス化 / 6-3. 変数宣言 / 6-8. コンストラクタ
---
Minecraft の架空の Forge mod「hoshi_mod」(hoshi_mod) では、登録するオブジェクトに `hoshi_mod:hoshi_wand` のような **ID (ResourceLocation)** を付けます。
この問題では、そのミニ版を作ります。

### 1. ResourceLocation クラス

| メンバ | 内容 |
| --- | --- |
| `String namespace` | MODID 側 (`hoshi_mod`) |
| `String path` | 登録名 (`hoshi_wand` など) |
| `ResourceLocation(String namespace, String path)` | コンストラクタ |
| `static ResourceLocation fromNamespaceAndPath(String namespace, String path)` | static ファクトリメソッド |
| `String toString()` | `namespace + ":" + path` を返す |

### 2. ModRegistry クラス (DeferredRegister のミニ版)

| メンバ | 内容 |
| --- | --- |
| `static int totalRegistered` | 全レジストリで登録された累計 (static 変数) |
| `final String modid` | このレジストリの MODID |
| `final List<String> names` | 登録名のリスト |
| `ModRegistry(String modid)` | コンストラクタ。`names` を空のリストに初期化する |
| `void register(String name)` | `names` に追加し、`totalRegistered` を 1 増やす |
| `String id(String name)` | `ResourceLocation.fromNamespaceAndPath(modid, name).toString()` を返す |
| `int count()` | `names.size()` を返す |

### 3. main
`ModRegistry` を 1 つ作り (`new ModRegistry("hoshi_mod")`)、入力された登録名をすべて `register` して、
登録ごとに `登録: hoshi_mod:hoshi_wand` の形式で `id(name)` を出力します。
最後に `登録数: ○件 / 累計: ○件` を出力します (`累計` は static 変数 `totalRegistered` の値)。

## 入力
```
件数 n
登録名1
...
登録名n
```

## 出力
登録ごとに 1 行、最後にまとめを 1 行出力します。
