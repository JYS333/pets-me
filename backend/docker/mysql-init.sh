#!/bin/bash
# 按固定顺序初始化业务库：RuoYi 系统表 → Quartz → 小程序认证 → 社区 → MBTI → 种子 → 后台字典/菜单/任务
set -euo pipefail
SQL_DIR=/docker-entrypoint-initdb.d/sql
run() {
  echo "[init] $1"
  mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" "${MYSQL_DATABASE}" < "${SQL_DIR}/$1"
}
run ry_20240629.sql
run quartz.sql
run pets-me-front-auth.sql
run pets-me-community.sql
run pets-me-community-mbti.sql
run pets-me-community-mbti-data.sql
run pets-me-community-pet-categories.sql
run pets-me-community-dicts.sql
run pets-me-community-menus.sql
run pets-me-community-jobs.sql
echo "[init] done"
