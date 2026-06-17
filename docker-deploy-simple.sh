#!/usr/bin/env bash
set -euo pipefail

# ============================================
# 疆红数创 - Docker 部署脚本（预构建版）
# 
# 此版本适用于已预编译好 JAR 和 dist 的场景。
# 服务器上只需要安装 Docker，不需要 Maven/Node.js。
#
# 使用方法：
#   1. cp .env.example .env
#   2. nano .env  # 修改 SERVER_IP、MYSQL_ROOT_PASSWORD
#   3. bash docker-deploy-simple.sh
#
# 停止服务：
#   docker compose down
# ============================================

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

echo "===== 疆红数创 Docker 部署 ====="
echo ""

# ---- 检查 Docker ----
if ! command -v docker &>/dev/null; then
  echo "❌ 未找到 Docker，请先安装：https://docs.docker.com/engine/install/"
  exit 1
fi

COMPOSE_CMD="docker compose"
if ! docker compose version &>/dev/null; then
  if command -v docker-compose &>/dev/null; then
    COMPOSE_CMD="docker-compose"
  else
    echo "❌ 未找到 Docker Compose。"
    exit 1
  fi
fi
echo "✅ Docker 已就绪"

# ---- 检查预构建产物 ----
if [ ! -f "target/xjredtravel-springboot-1.0.0.jar" ]; then
  echo "❌ 缺少后端 JAR：target/xjredtravel-springboot-1.0.0.jar"
  exit 1
fi
if [ ! -d "frontend/dist" ] || [ ! -f "frontend/dist/index.html" ]; then
  echo "❌ 缺少前端构建产物：frontend/dist/"
  exit 1
fi
echo "✅ 预构建产物已就绪"

# ---- 检查 .env ----
if [ ! -f ".env" ]; then
  if [ -f ".env.example" ]; then
    cp .env.example .env
    echo "⚠️  已从 .env.example 创建 .env"
    echo "   请编辑 .env 将 SERVER_IP 改为你的服务器公网IP，完成后重新运行。"
    exit 0
  else
    echo "❌ 缺少 .env 文件。"
    exit 1
  fi
fi
echo "✅ .env 已就绪"

# ---- 加载 .env 变量（MYSQL_ROOT_PASSWORD、SQL_IMPORT_FILE 等）----
set -a
source .env
set +a

# ---- 停止旧容器 ----
echo ""
echo "停止旧容器（如有）..."
$COMPOSE_CMD down 2>/dev/null || true

# ---- 构建镜像 ----
echo ""
echo "构建 Docker 镜像..."
$COMPOSE_CMD build --no-cache

# ---- 启动 MySQL ----
echo ""
echo "启动 MySQL..."
$COMPOSE_CMD up -d mysql
echo "等待 MySQL 就绪..."
for i in $(seq 1 30); do
  if $COMPOSE_CMD exec mysql mysqladmin ping -h localhost -u root -p"${MYSQL_ROOT_PASSWORD}" --silent 2>/dev/null; then
    echo "✅ MySQL 已就绪"
    break
  fi
  sleep 3
done

# ---- 导入 SQL（仅首次，库为空时）----
SQL_FILE="${SQL_IMPORT_FILE:-xjredtravel.sql}"
if [ -f "$SQL_FILE" ]; then
  COUNT=$($COMPOSE_CMD exec -T mysql mysql -u root -p"${MYSQL_ROOT_PASSWORD}" xjredtravel -sN -e "SELECT COUNT(*) FROM landmarks;" 2>/dev/null || echo "0")
  if [ "$COUNT" = "0" ] || [ -z "$COUNT" ]; then
    echo ""
    echo "导入旧数据库 $SQL_FILE ..."
    docker cp "$SQL_FILE" xjredtravel-mysql:/tmp/import.sql
    $COMPOSE_CMD exec -T mysql sh -c "mysql -u root -p\"${MYSQL_ROOT_PASSWORD}\" xjredtravel < /tmp/import.sql"
    echo "✅ SQL 导入完成"
  else
    echo "✅ 数据库已有数据（$COUNT 条 landmarks），跳过导入"
  fi
else
  echo "⚠️  未找到 $SQL_FILE，将使用 JSON 自动导入"
fi

# ---- 启动后端和前端 ----
echo ""
echo "启动后端和前端..."
$COMPOSE_CMD up -d backend frontend
echo "等待后端启动..."
sleep 15

# ---- 完成 ----
echo ""
echo "==================================="
echo "  🎉 部署完成！"
echo "==================================="
echo ""
if [ "${SERVER_IP}" != "your-server-ip" ] && [ -n "${SERVER_IP}" ]; then
  if [ "${FRONTEND_PORT:-80}" = "80" ]; then
    echo "  访问：http://${SERVER_IP}/travel/"
  else
    echo "  访问：http://${SERVER_IP}:${FRONTEND_PORT}/travel/"
  fi
else
  echo "  访问：http://<服务器IP>/travel/"
fi
echo ""
echo "  查看日志: $COMPOSE_CMD logs -f"
echo "  重启:     $COMPOSE_CMD restart"
echo "  停止:     $COMPOSE_CMD down"
echo "  清数据:   $COMPOSE_CMD down -v"
echo ""
