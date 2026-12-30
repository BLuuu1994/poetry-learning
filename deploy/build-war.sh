#!/usr/bin/env bash
# 古诗文讲解学习网站 —— 一键打 WAR 包（密码运行时注入，不打进 WAR）
# 用法：在 Git Bash 或 Linux 下执行  bash deploy/build-war.sh
# 部署前在服务器 Tomcat 环境注入：GSW_DB_URL / GSW_DB_USERNAME / GSW_DB_PASSWORD
#                                 GSW_UPLOAD_DIR / GSW_AI_API_KEY（可选）
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEPLOY="$ROOT/deploy"
OUT="$DEPLOY/gsw.war"
BUILD_DIR="$DEPLOY/.build-war"
trap 'rm -rf "$BUILD_DIR"' EXIT
rm -rf "$BUILD_DIR"

echo "[1/5] 检查编译产物..."
if [[ ! -d "$ROOT/build/classes/com/gsw" ]]; then
  echo "错误：未找到 build/classes/com/gsw，请先在 IDEA 中 Build Project 或使用 javac 编译全部源码。"
  exit 1
fi
if [[ ! -f "$ROOT/WebContent/WEB-INF/lib/mysql-connector-j-8.0.33.jar" ]]; then
  echo "错误：WEB-INF/lib 缺少依赖 jar。"
  exit 1
fi

echo "[2/5] 检查数据库配置（WAR 内只保留脱敏模板）..."
if [[ -n "${DB_PROPERTIES:-}" ]]; then
  if [[ ! -f "$DB_PROPERTIES" ]]; then
    echo "错误：DB_PROPERTIES 指向的文件不存在：$DB_PROPERTIES"
    exit 1
  fi
  PROP_SRC="$DB_PROPERTIES"
else
  PROP_SRC="$ROOT/src/db.properties"
fi
if grep -Eq '^jdbc\.password=[^[:space:]]+' "$PROP_SRC" && ! grep -Eiq '请替换|CHANGE_ME|your_|placeholder|example' "$PROP_SRC"; then
  echo "警告：$PROP_SRC 中似乎存在明文数据库密码；强烈建议使用环境变量 GSW_DB_PASSWORD 注入，不要将明文密码打进 WAR 或提交仓库。"
fi
if [[ -f "$DEPLOY/db.properties" ]]; then
  echo "提示：检测到 deploy/db.properties，本脚本不再把它打进 WAR；请改用服务器环境变量 GSW_DB_* 注入。"
fi

echo "[3/5] 组装 WAR 目录..."
mkdir -p "$BUILD_DIR/WEB-INF/classes"
cp -r "$ROOT/WebContent/." "$BUILD_DIR/"
cp -r "$ROOT/build/classes/com" "$BUILD_DIR/WEB-INF/classes/"
cp "$PROP_SRC" "$BUILD_DIR/WEB-INF/classes/db.properties"
[[ -f "$DEPLOY/robots.txt" ]] && cp "$DEPLOY/robots.txt" "$BUILD_DIR/robots.txt"
[[ -f "$DEPLOY/sitemap.xml" ]] && cp "$DEPLOY/sitemap.xml" "$BUILD_DIR/sitemap.xml"

echo "[4/5] 打包..."
if command -v cygpath >/dev/null 2>&1; then
  OUT_WIN="$(cygpath -w "$OUT")"
  BUILD_WIN="$(cygpath -w "$BUILD_DIR")"
else
  OUT_WIN="$OUT"
  BUILD_WIN="$BUILD_DIR"
fi
JAR_ARGS=()
for entry in index.jsp static prototype WEB-INF robots.txt sitemap.xml; do
  [[ -e "$BUILD_DIR/$entry" ]] && JAR_ARGS+=(-C "$BUILD_WIN" "$entry")
done
jar cf "$OUT_WIN" "${JAR_ARGS[@]}"

echo "[5/5] 校验关键内容..."
for f in "index.jsp" "WEB-INF/web.xml" "WEB-INF/classes/db.properties" "WEB-INF/classes/com/gsw/util/DbUtil.class" "WEB-INF/lib/mysql-connector-j-8.0.33.jar"; do
  if ! jar tf "$OUT_WIN" | grep -qx "$f"; then
    echo "错误：WAR 中缺少 $f"
    exit 1
  fi
done
echo "完成：$OUT  ($(du -h "$OUT" | cut -f1))"
echo "下一步：上传 $OUT 到服务器 /var/lib/tomcat9/webapps/ROOT.war，配置 GSW_DB_* 环境变量后重启 tomcat9"
