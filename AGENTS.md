# AGENTS.md

## リポジトリ管理主体・運用方針

- **管理主体**: `KAMONEGINABE`（個人・共同開発者向けの公開フォーク）
- **対象リポジトリ（書き込み許可）**: `KAMONEGINABE/Astral-Sorcery-1.20.1-Port`
- **上流リポジトリ（読み取り専用）**: `MrWizard94-Compile/Astral-Sorcery-1.20.1-Port`

## GitHub 操作ルール（エージェント向け）

- PR・Issue の作成・編集・コメント、`git push` などの書き込み操作は `KAMONEGINABE/Astral-Sorcery-1.20.1-Port` のみに限定する。
- `gh` で書き込み操作を行う際は、上流リポジトリへの誤爆を防ぐため必ず `-R KAMONEGINABE/Astral-Sorcery-1.20.1-Port` を明示する。
- 上流リポジトリ（`MrWizard94-Compile/Astral-Sorcery-1.20.1-Port`）への書き込み操作は行わない。
- 本リポジトリは公開（Public）フォークであるため、コミット・PR・Issue に機密情報や不要なローカル環境情報を記載しない。
- Issues は Collaborators Only 設定で共同開発タスクの管理に使用する。

## Git リモート構成

- `origin`: `https://github.com/KAMONEGINABE/Astral-Sorcery-1.20.1-Port.git`（作業・push 先）
- `upstream`: `https://github.com/MrWizard94-Compile/Astral-Sorcery-1.20.1-Port.git`（上流の参照・追従用）
