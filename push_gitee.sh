#!/usr/bin/env bash
# ============================================================
# 一键推送 Gitee：无 LFS 单提交快照（自动完成整条流水线）
# 用法:
#   bash push_gitee.sh                 # 用默认提交信息
#   bash push_gitee.sh "我的提交信息"   # 自定义提交信息
#
# 说明:
#   - 基于当前 master 的【已提交】状态生成快照，未提交的改动不会包含
#   - 只推 Gitee，不影响本地 master 与 GitHub
#   - 原理: 临时 git clone -> 删 .git -> 重新 init -> 去掉 .gitattributes
#     的 LFS 行 -> 单提交 -> push，全程不动主仓库
#   - Gitee 只保存"当前快照"，每次推送会 force 覆盖其 master（旧快照无保留价值）
# ============================================================
set -euo pipefail

REPO_DIR="$(cd "$(dirname "$0")" && pwd)"
GITEE_URL="https://gitee.com/wu-qiong1024/red-tourism-platform.git"
USER_NAME="年年"
USER_EMAIL="2642175425@qq.com"

cd "$REPO_DIR"

# 0. 环境检查
if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  echo "❌ 当前目录不是 git 仓库" >&2
  exit 1
fi
HEAD_SHA="$(git rev-parse --short HEAD)"

# 0b. 未提交改动提醒
if git status --porcelain | grep -q .; then
  echo "⚠ 工作区有未提交改动，快照只含【已提交】内容（master=$HEAD_SHA）。"
  echo "  如需把改动一起推上去，先执行 git add -A && git commit 再跑本脚本。"
else
  echo "工作区干净，快照基于 master=$HEAD_SHA"
fi

# 1. 临时克隆（no-hardlinks，可带未提交文件引用，但这里取已提交状态）
TMP="$(mktemp -d /tmp/gitee_snap.XXXXXX 2>/dev/null || echo /tmp/gitee_snap_$$)"
trap 'cd / >/dev/null 2>&1; rm -rf "$TMP" 2>/dev/null || true' EXIT

echo "① 克隆当前仓库到临时目录..."
git clone --no-hardlinks . "$TMP/snap" >/dev/null 2>&1
cd "$TMP/snap"

# 2. 剥离历史与 LFS 追踪
rm -rf .git
git init -b master >/dev/null 2>&1
[ -f .gitattributes ] && sed -i '/filter=lfs/d' .gitattributes
echo "② 已去除 .gitattributes 的 LFS 追踪（.ttf/.woff/.woff2 按普通文件提交）"

# 3. 单提交
git add -A
N_FILES="$(git diff --cached --name-only | wc -l)"
MSG="${1:-丝路红笺 RedTravelProject 快照 $(date +%Y-%m-%d)}"
echo "③ 将生成单提交：$N_FILES 个文件（默认排除 .gitignore 项如 .idea/、*.bak、node_modules/）"
echo "   提交信息：$MSG"

# 4. 确认后推送（对外操作，需确认；将 force 覆盖 Gitee 现有快照）
read -r -p "确认推送并覆盖 Gitee 快照? (y/N) " ans
if [[ "$ans" != "y" && "$ans" != "Y" ]]; then
  echo "已取消，未做任何更改。"
  exit 1
fi

git -c user.name="$USER_NAME" -c user.email="$USER_EMAIL" commit -m "$MSG" >/dev/null
git remote add gitee "$GITEE_URL"
# Gitee 是"只存当前快照"的单提交镜像，新快照无共同祖先，必然非快进 → 必须 force push 覆盖旧快照
git push -f -u gitee master
SNAP_SHA="$(git rev-parse --short HEAD)"

cd "$REPO_DIR"
echo "✅ Gitee 快照推送完成: $SNAP_SHA（$N_FILES 个文件）"
echo "   本地 master=$HEAD_SHA 未受影响，GitHub 也未动。"
