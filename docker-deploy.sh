#!/usr/bin/env bash
set -euo pipefail

# ============================================
# 疆红数创 - Docker 一键部署脚本
# 
# 使用方法：
#   1. 配置环境变量：
#      cp .env.example .env
#      nano .env  # 修改 SERVER_IP、MYSQL_ROOT_PASSWORD 等
#
#   2. 运行部署：
#      bash docker-deploy.sh
#
#   3. 查看日志：
#      docker compose logs -f
#
#   4. 停止服务：
#      docker compose down
#
# 注意事项：
#   - 需要提前安装 Docker 和 Docker Compose
#   - MySQL 数据持久化存储在 Docker volume 中
#   - 上传文件目录通过 UPLOADS_DIR 指定（默认 /opt/xjredtravel/uploads）
# ============================================

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

# ---- 检查依赖 ----
echo "===== [1/6] 检查环境 ====="
if ! command -v docker &>/dev/null; then
  echo "❌ 未找到 Docker，请先安装 Docker。"
  exit 1
fi

COMPOSE_CMD="docker compose"
if ! docker compose version &>/dev/null; then
  # 回退到 docker-compose (旧版)
  if command -v docker-compose &>/dev/null; then
    COMPOSE_CMD="docker-compose"
  else
    echo "❌ 未找到 Docker Compose。"
    exit 1
  fi
fi
echo "✅ Docker / Docker Compose 已就绪"

# ---- 检查 .env 文件 ----
echo ""
echo "===== [2/6] 检查配置文件 ====="
if [ ! -f ".env" ]; then
  if [ -f ".env.example" ]; then
    echo "⚠️  未找到 .env 文件，已从 .env.example 自动创建。"
    echo "   请编辑 .env 文件，将 SERVER_IP 和 MYSQL_ROOT_PASSWORD 改为实际值后重新运行。"
    cp .env.example .env
    exit 0
  else
    echo "❌ 未找到 .env 或 .env.example 文件。"
    exit 1
  fi
fi

SERVER_IP=$(grep -E '^SERVER_IP=' .env | cut -d'=' -f2-)
if [ "$SERVER_IP" = "your-server-ip" ] || [ -z "$SERVER_IP" ]; then
  echo "⚠️  .env 中的 SERVER_IP 仍为默认值 'your-server-ip'。"
  echo "   暂时继续部署，后续可通过浏览器 http://<服务器IP>/travel/ 访问。"
fi
echo "✅ 配置文件已就绪"

# ---- 准备数据导入文件 ----
echo ""
echo "===== [3/6] 准备数据文件（JSON导入 + 静态资源）====="
DATA_DIR="src/main/resources/data"
if [ -d "docs/backup" ]; then
  mkdir -p "$DATA_DIR"
  for f in landmarks-list.json landmarks-detail.json quiz.json; do
    if [ -f "docs/backup/$f" ] && [ ! -f "$DATA_DIR/$f" ]; then
      cp "docs/backup/$f" "$DATA_DIR/$f"
      echo "  ✅ 已复制 docs/backup/$f → $DATA_DIR/$f"
    fi
  done
else
  echo "  ⚠️  docs/backup 目录不存在，跳过 JSON 数据文件准备"
fi

# ---- 预构建后端 JAR ----
echo ""
echo "===== [4/6] 预构建后端 JAR（宿主机本地 Maven）====="
JAR_FILE="target/xjredtravel-springboot-1.0.0.jar"
if [ -f "$JAR_FILE" ]; then
  echo "✅ JAR 已存在，跳过编译: $JAR_FILE"
else
  echo "正在编译，请确保已配置 Maven 国内镜像（settings.xml 添加阿里云镜像）..."
  if command -v mvn &>/dev/null; then
    mvn clean package -DskipTests -B
    echo "✅ JAR 编译完成"
  else
    echo "❌ 未找到 mvn 命令。请安装 Maven 并确保能正常下载依赖。"
    echo "   可参考：https://maven.apache.org/install.html"
    exit 1
  fi
fi

# ---- 预构建前端 dist ----
echo ""
echo "===== [5/6] 预构建前端 dist（宿主机本地 npm）====="
if [ -d "frontend/dist" ] && [ -f "frontend/dist/index.html" ]; then
  echo "✅ 前端 dist 已存在，跳过构建"
else
  echo "正在构建，请确保已配置 npm 国内镜像（npm config set registry https://registry.npmmirror.com）..."
  if command -v npm &>/dev/null; then
    pushd frontend >/dev/null
    npm install
    npm run build
    popd >/dev/null
    echo "✅ 前端构建完成"
  else
    echo "❌ 未找到 npm 命令。请安装 Node.js。"
    exit 1
  fi
fi

# ---- 创建上传目录 ----
echo ""
echo "===== 创建持久化目录 ====="
UPLOADS_DIR=$(grep -E '^UPLOADS_DIR=' .env | cut -d'=' -f2-)
UPLOADS_DIR="${UPLOADS_DIR:-/opt/xjredtravel/uploads}"
if [ ! -d "$UPLOADS_DIR" ]; then
  sudo mkdir -p "$UPLOADS_DIR"
  echo "✅ 已创建上传目录: $UPLOADS_DIR"
else
  echo "✅ 上传目录已存在: $UPLOADS_DIR"
fi

# ---- 构建并启动（分阶段：先启 MySQL，导数据，再启后端和前端）----
echo ""
echo "===== [6/6] 构建镜像并启动服务 ====="
echo "  [6.1] 构建镜像..."
$COMPOSE_CMD build --no-cache

echo "  [6.2] 启动 MySQL..."
$COMPOSE_CMD up -d mysql

echo "  等待 MySQL 就绪..."
for i in $(seq 1 30); do
  if $COMPOSE_CMD exec mysql mysqladmin ping -h localhost -u root -p"${MYSQL_ROOT_PASSWORD:-}" --silent 2>/dev/null; then
    echo "  ✅ MySQL 已就绪"
    break
  fi
  echo "    等待中... ($i/30)"
  sleep 3
done

# ---- 导入旧数据库 SQL（如果存在且数据库为空）----
echo ""
echo "===== 导入数据库 ====="
SQL_FILE="${SQL_IMPORT_FILE:-xjredtravel.sql}"
if [ -f "$SQL_FILE" ]; then
  LANDMARK_COUNT=$($COMPOSE_CMD exec -T mysql mysql -u root -p"${MYSQL_ROOT_PASSWORD:-}" xjredtravel -sN -e "SELECT COUNT(*) FROM landmarks;" 2>/dev/null || echo "0")
  if [ "$LANDMARK_COUNT" = "0" ] || [ -z "$LANDMARK_COUNT" ]; then
    echo "  数据库为空，开始导入 $SQL_FILE ..."
    docker cp "$SQL_FILE" xjredtravel-mysql:/tmp/import.sql
    $COMPOSE_CMD exec -T mysql sh -c "mysql -u root -p\"${MYSQL_ROOT_PASSWORD:-}\" xjredtravel < /tmp/import.sql"
    echo "  ✅ SQL 导入完成"
  else
    echo "  ✅ 数据库已有 $LANDMARK_COUNT 条 landmarks，跳过 SQL 导入"
  fi
else
  echo "  ⚠️  未找到 $SQL_FILE，将使用 JSON 自动导入数据"
fi

echo ""
echo "  [6.3] 启动后端和前端..."
$COMPOSE_CMD up -d backend frontend

echo "  等待后端启动..."
sleep 12
if $COMPOSE_CMD ps | grep -q 'xjredtravel-backend.*Up'; then
  echo "  ✅ 后端已就绪"
else
  echo "  ⚠️  后端可能仍在启动中，请查看日志："
  echo "     $COMPOSE_CMD logs backend"
fi

# ---- 完成 ----
echo ""
echo "==================================="
echo "  🎉 疆红数创部署完成！"
echo "==================================="
echo ""
echo "  访问地址："
if [ "$SERVER_IP" != "your-server-ip" ] && [ -n "$SERVER_IP" ]; then
  echo "    主页:    http://${SERVER_IP}/travel/"
  echo "    API:     http://${SERVER_IP}/travel/api/"
else
  FRONTEND_PORT=$(grep -E '^FRONTEND_PORT=' .env | cut -d'=' -f2-)
  FRONTEND_PORT="${FRONTEND_PORT:-80}"
  echo "    主页:    http://<服务器IP>:${FRONTEND_PORT}/travel/"
  echo "    API:     http://<服务器IP>:${FRONTEND_PORT}/travel/api/"
fi
echo ""
echo "  常用命令："
echo "    查看日志:   $COMPOSE_CMD logs -f"
echo "    查看后端日志: $COMPOSE_CMD logs -f backend"
echo "    重启服务:   $COMPOSE_CMD restart"
echo "    停止服务:   $COMPOSE_CMD down"
echo "    停止并清数据: $COMPOSE_CMD down -v"
echo ""
