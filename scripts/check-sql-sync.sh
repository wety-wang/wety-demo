#!/usr/bin/env bash
# 校验 Flyway 迁移脚本 (backend/demo-admin/src/main/resources/db/migration/) 与 deploy/sql/ 基线及升级脚本一致性
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
MIGRATION_DIR="$REPO_ROOT/backend/demo-admin/src/main/resources/db/migration"
DEPLOY_SQL_DIR="$REPO_ROOT/backend/deploy/sql"
INIT_DB_SQL="$DEPLOY_SQL_DIR/init-db.sql"

errors=0

echo "[SQL Sync Check] 检查迁移脚本与 deploy/sql 一致性..."

# 1. 校验 V1/V2/V3... 与 deploy/sql/upgrade-v* 一一对应
for migration_file in "$MIGRATION_DIR"/V[1-9]__*.sql; do
    [ -e "$migration_file" ] || continue
    base_name="$(basename "$migration_file")"
    version="${base_name%%__*}"
    version_num="${version#V}"
    upgrade_matches=("$DEPLOY_SQL_DIR"/upgrade-v"${version_num}"-*.sql)
    if [ ! -e "${upgrade_matches[0]}" ]; then
        echo "[ERROR] 缺少对应的增量脚本: $DEPLOY_SQL_DIR/upgrade-v${version_num}-*.sql (对应 $base_name)" >&2
        errors=$((errors + 1))
        continue
    fi
done

# 2. 校验 V*.sql 创建的所有表和关键种子均已同步写入 init-db.sql
while IFS= read -r table_name; do
    if ! grep -qiE "CREATE TABLE( IF NOT EXISTS)? \`?${table_name}\`?" "$INIT_DB_SQL"; then
        echo "[ERROR] init-db.sql 缺少表定义: $table_name" >&2
        errors=$((errors + 1))
    fi
done < <(grep -hiE "CREATE TABLE( IF NOT EXISTS)?" "$MIGRATION_DIR"/V*.sql | sed -E 's/.*CREATE TABLE( IF NOT EXISTS)?[[:space:]]+\`?([a-zA-Z0-9_]+)\`?.*/\2/I' | sort -u)

# 3. 校验 V3 关键变更：account_session 不应再保留 uk_account_code 且应包含 idx_account_session_account_code 与 job-clean-orphan-files
if grep -q "uk_account_code" "$INIT_DB_SQL"; then
    echo "[ERROR] init-db.sql 仍包含旧唯一索引 uk_account_code，未同步 V3 变更" >&2
    errors=$((errors + 1))
fi
for required_token in "idx_account_session_account_code" "job-clean-orphan-files"; do
    if ! grep -q "$required_token" "$INIT_DB_SQL"; then
        echo "[ERROR] init-db.sql 缺少 V3 关键标识: $required_token" >&2
        errors=$((errors + 1))
    fi
done

if [ "$errors" -gt 0 ]; then
    echo "[FAILED] 共发现 $errors 处 SQL 不一致，请同步修正。" >&2
    exit 1
fi

echo "[PASS] Flyway 迁移脚本与 deploy/sql 基线校验通过。"
