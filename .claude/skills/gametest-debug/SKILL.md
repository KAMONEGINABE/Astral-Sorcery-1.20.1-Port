---
name: gametest-debug
description: >-
  Forge 1.20.1 の runGameTestServer を使ったサーバー側テストの作成・実行・デバッグを行うときに使用する。
  python scripts/gametest.py 経由での低トークン実行、新規テストクラスのテンプレート設定罠、
  後片付けと品質ゲート、1.16.5 リファレンス参照ルールを提供する。
---

# GameTest デバッグ手順（Astral Sorcery 1.20.1）

## 1. JUnit と GameTest の使い分け

- **JUnit 5 (`./gradlew test --tests <Class>.<method>`)**: ワールド不要な純粋ロジック・数式・NBT・パケットの encode/decode 検証。起動が速いためまずこちらを優先する。
- **GameTest (`python scripts/gametest.py`)**: `ServerLevel` や `BlockEntity` の tick、自動リンク、マルチブロック判定、Capability、データパック読み込み（レシピ / タグ / LootTable / 進捗）など、実サーバー環境が必須の検証に絞って使う。
- 描画・パーティクル・GUI・`RemotePlayer` 側の実受信挙動は `runGameTestServer` では検証できない。

## 2. 実行方法とログ確認

`./gradlew runGameTestServer` を直叩きすると `DEBUG` / `REGISTRIES` ログで 1,200 行超（約 145 KB）が出力されコンテキストを圧迫するため、必ずラッパー経由で実行する。

```bash
python scripts/gametest.py
```

主なオプション:
- `--verbose-gradle`: レジストリ登録調査などで Forge の `debug` / `REGISTRIES` ログをそのまま生ログへ残したい場合に指定（標準出力は引き続き要約される）。
- `--timeout <sec>`: タイムアウト秒数を変更（既定 `300` 秒、超過時はプロセスツリーごと終了）。
- `--raw-log <path>`: 生ログ出力先を変更（既定 `run/logs/gametest-wrapper-raw.log`）。

出力の読み方:
- 1 行目の `status`（`PASS` / `FAIL` / `COMPILE_FAIL` / `TIMEOUT`）と `exit` を確認する。終了コード 0 でも完了マーカー欠落時は fail-closed で `FAIL` になる。
- `PASS` であっても裏で発生した異常を見落とさないよう、`[RUNTIME ERRORS]` および `[SUSPICIOUS WARNS]` が表示された場合は内容を確認する。
- 深掘りが必要なときだけ以下を部分読み取りする:
  - `run/logs/gametest-wrapper-raw.log`（ラッパーが保存したコンソール全量）
  - `run/logs/debug.log`（静音化実行時でも Forge が出力する詳細デバッグログ。`[Astral Sorcery/]` の接続ログなどを含む）

## 3. 新規・一時デバッグ用 GameTest の書き方

既存の `AstralGameTests.java`（1,100 行超）へ複数人で追記するとマージコンフリクトしやすいため、`src/main/java/hellfirepvp/astralsorcery/test/` 配下に機能別または一時検証用の別クラスを作成する。

### Forge 1.20.1 固有のテンプレート罠

別クラスで共通プラットフォーム `astralgametests.platform.nbt` を再利用する場合は、**必ず `@PrefixGameTestTemplate(false)` を付与する**。付け忘れると Forge が `<小文字クラス名>.platform.nbt` を探して失敗する。

```java
package hellfirepvp.astralsorcery.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class ExampleDebugGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    @GameTest(template = PLATFORM)
    public void testSomething(GameTestHelper helper) {
        // WorldNetworkHandler など絶対座標を扱う API には helper.absolutePos(...) を渡す。
        helper.succeed();
    }
}
```

### 共通プラットフォームの座標系

- サイズ: `9 × 5 × 9`（石床 `y = 0`、作業空間 `y = 1..4`）
- 中央の配置基準点: `new BlockPos(4, 1, 4)`
- `WorldNetworkHandler` などワールド座標を扱う API へ渡す際は `helper.absolutePos(relPos)` で変換する。
- **境界と `SavedData` クリーンアップの注意**: テスト構造物は X 方向 13 ブロック間隔で並ぶため、配置・登録座標は必ず `9 × 5 × 9` 内（`x = 0..8, z = 0..8`）に収める。実ブロックを置かず `WorldNetworkHandler` 等の `SavedData` へ直接ノード登録する場合は、`run/world/` 再利用時のゴースト残留を防ぐため `try ... finally` で必ず `removeNode` 等による後片付けを行う。

## 4. 後片付けと品質ゲート

- `src/main/java/hellfirepvp/astralsorcery/test/` 配下は本番 JAR に含まれ、Checkstyle / SpotBugs の検査対象でもある（`build.gradle` で除外されているのは `test/harness/**` のみ）。
- 原因調査だけの一時テストクラス・デバッグ出力は、コミット / PR 前に必ず削除する。
- 恒久的な回帰テストとして残す場合は機能別クラスに整理し、`./gradlew check test`（Checkstyle / SpotBugs / JUnit）が通ることを確認する。

## 5. 未知バグ調査時の仕様基準

- 現行の 1.20.1 実装だけを読んで期待値を書くと、移植バグや仕様欠落を正解として追認してしまう（循環検証）。
- 期待値を決める際は、リポジトリ内の原作参照ソース（`.claude/reference/AstralSorcery-1.16/`）を基準に確認する。

## 6. トラブルシューティング

- **メモリ不足**: `runGameTestServer` は Gradle（最大 `-Xmx3G`）と Minecraft サーバーの 2 JVM を同時起動するため、空き RAM 3〜4 GB 程度を確保して実行する（ローカル LLM 等との同時稼働に注意）。
- **Gradle 8.8 スクリプトキャッシュ破損**: `build.gradle` 14 行目で `NoClassDefFoundError: build_...$_run_closure1` が出た場合は、`~/.gradle/caches/jars-9/` 配下の該当 `proj` エントリ破損が原因の可能性がある。Maven / Forge 依存キャッシュは消さず、該当の破損フォルダだけを削除して再実行する。
