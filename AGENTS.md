# AGENTS.md

## リポジトリ管理主体・運用方針

- **管理主体**: `KAMONEGINABE`（個人・共同開発者向けの公開フォーク）
- **対象リポジトリ（書き込み許可）**: `KAMONEGINABE/Astral-Sorcery-1.20.1-Port`
- **上流リポジトリ（読み取り専用）**: `MrWizard94-Compile/Astral-Sorcery-1.20.1-Port`

## GitHub 操作ルール（エージェント向け）

- PR・Issue の作成・編集・コメント、`git push` などの書き込み操作は `KAMONEGINABE/Astral-Sorcery-1.20.1-Port` のみに限定する。
- `gh` で書き込み操作を行う際は、上流リポジトリへの誤爆を防ぐため必ず `-R KAMONEGINABE/Astral-Sorcery-1.20.1-Port` を明示する。
- 上流リポジトリ（`MrWizard94-Compile/Astral-Sorcery-1.20.1-Port`）への書き込み操作は行わない。
- 本リポジトリは公開（Public）フォークであるため、コミット・PR・Issue に機密情報、Webhook URL、ローカル環境固有のパスやサーバー設定を記載しない。
- Issues は Collaborators Only 設定で共同開発タスクの管理に使用する。

## タスク管理・エージェント間連携ルール

- タスク管理は `KAMONEGINABE/Astral-Sorcery-1.20.1-Port` の GitHub Issues に一元化する。
- 二重着手を防ぐため、作業着手時は対象 Issue に Assignee を付け、ブランチ名と変更予定の主要ファイルをコメントする。
- 確定した仕様・方針・現在地は Issue 本文へ集約し、途中経過や引き継ぎは以下の定型フォーマットでコメントする：
  - **State**: `investigating` / `implementing` / `blocked` / `handoff`
  - **Branch / PR**: ブランチ名（あれば `#PR番号`）
  - **Touching**: 変更・変更予定の主要ファイル
  - **Summary / Next**: 要点・相手側へ引き継ぎたい前提や注意点
- 個別タスクに属さない横断連絡・共通基盤の変更予告・`upstream` 追従の共有は、横断連絡スレッド（`#4`）を使用する。

## ブランチ・PR・品質チェック

- 並行作業時の競合を避けるため、変更は原則として機能ブランチを切り PR を作成する。マージおよび `force-push` は人間が行う。
- push / PR 作成前に `./gradlew check test`（Checkstyle / SpotBugs / ユニットテスト）が通ることを確認する。

## エージェント設定ファイル・Skills の運用方針

- Claude Code はディレクトリ直下に `CLAUDE.md` が無い場合に `AGENTS.md` へフォールバックする一方、`CLAUDE.md` が存在すると `AGENTS.md` を無視する仕様のため、**本リポジトリには `CLAUDE.md` を配置しない**。
- プロジェクト共通の Agent Skills 正本は `.claude/skills/` に配置し、Antigravity は `.agents/skills.json` から参照する（コピーやシンボリックリンクによる二重管理を避ける）。
- `.claude/upstream-backup/` を含む `.claude/` 配下の他ファイルは Fork 元開発者由来のバックアップ・参照資産であり、本フォークの運用ルールはルート `AGENTS.md` を正とする。

## GameTest デバッグ運用

- `runGameTestServer` を使ったサーバー側テストの作成・実行・デバッグを行う場合は、事前に `.claude/skills/gametest-debug/SKILL.md` を読み込み、`./gradlew runGameTestServer` を直叩きせず `python scripts/gametest.py` 経由で実行すること。

## Git リモート構成

- `origin`: `https://github.com/KAMONEGINABE/Astral-Sorcery-1.20.1-Port.git`（作業・push 先）
- `upstream`: `https://github.com/MrWizard94-Compile/Astral-Sorcery-1.20.1-Port.git`（上流の参照・追従用）
