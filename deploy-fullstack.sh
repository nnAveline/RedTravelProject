#!/usr/bin/env bash
set -euo pipefail

# Fullstack deployment for Vue(frontend) + Spring Boot(backend)
# Usage:
#   chmod +x deploy-fullstack.sh
#   DOMAIN=demo.example.com DB_URL='jdbc:mysql://127.0.0.1:3306/xjredtravel?...' DB_USER=root DB_PASS=xxx ./deploy-fullstack.sh

JAR_NAME="xjredtravel-springboot-1.0.0.jar"
BACKEND_PORT="${BACKEND_PORT:-8080}"
BACKEND_DIR="${BACKEND_DIR:-/opt/xjredtravel/backend}"
FRONTEND_DIR="${FRONTEND_DIR:-/var/www/xjredtravel/travel}"
NGINX_TEMPLATE="${NGINX_TEMPLATE:-deployment/nginx-vue-spring.conf}"
NGINX_SITE_PATH="${NGINX_SITE_PATH:-/etc/nginx/conf.d/xjredtravel.conf}"
DOMAIN="${DOMAIN:-your-domain.com}"

DB_URL="${DB_URL:-}"
DB_USER="${DB_USER:-}"
DB_PASS="${DB_PASS:-}"

echo "[1/6] Checking dependencies..."
command -v java >/dev/null
command -v mvn >/dev/null
command -v node >/dev/null
command -v npm >/dev/null
command -v nginx >/dev/null

echo "[2/6] Building backend..."
mvn clean package -DskipTests

echo "[3/6] Building frontend..."
pushd frontend >/dev/null
npm install
npm run build
popd >/dev/null

echo "[4/6] Publishing artifacts..."
sudo mkdir -p "$BACKEND_DIR" "$FRONTEND_DIR"
sudo cp "target/$JAR_NAME" "$BACKEND_DIR/$JAR_NAME"
sudo rsync -a --delete "frontend/dist/" "$FRONTEND_DIR/"

echo "[5/6] Restarting backend process..."
if pgrep -f "$JAR_NAME" >/dev/null; then
  pkill -f "$JAR_NAME"
  sleep 2
fi
sudo mkdir -p /var/log/xjredtravel
if [[ -z "$DB_URL" || -z "$DB_USER" || -z "$DB_PASS" ]]; then
  echo "DB_URL / DB_USER / DB_PASS is empty."
  echo "Please set them before running this script."
  exit 1
fi
sudo nohup java -jar "$BACKEND_DIR/$JAR_NAME" \
  --spring.profiles.active=prod \
  --server.port="$BACKEND_PORT" \
  --spring.datasource.url="$DB_URL" \
  --spring.datasource.username="$DB_USER" \
  --spring.datasource.password="$DB_PASS" \
  > /var/log/xjredtravel/app.log 2>&1 &

echo "[6/6] Configuring and reloading nginx..."
tmp_conf="$(mktemp)"
sed "s/server_name your-domain.com;/server_name ${DOMAIN};/g" "$NGINX_TEMPLATE" > "$tmp_conf"
sudo cp "$tmp_conf" "$NGINX_SITE_PATH"
rm -f "$tmp_conf"
sudo nginx -t
sudo systemctl reload nginx

echo
echo "Deployment finished."
echo "Frontend URL:  http://$DOMAIN/travel/"
echo "Backend URL:   http://$DOMAIN/travel/api/"
echo "Backend logs:  /var/log/xjredtravel/app.log"
