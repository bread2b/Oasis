#!/usr/bin/env bash
# 批6 最终验证（不开窗口）：
#   1. javac -Xlint:all --release 17 编译 core + lwjgl3 全部 .java（需要 gdx / gdx-backend-lwjgl3 / lwjgl jar）
#   2. headless 回归 HeadlessRegression（地图确定性、道具链门控、30 件可获取、展示 + 存档、目标链、资产）
#   3. Python 资产检查 check_assets.py
# 环境：JAVA_HOME 或 PATH 里有 JDK 17+；LIBS 目录放上述 3 个 jar（默认 $HOME/.cache/oasis-build/libs）。编译产物放临时目录。
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$HERE/../.." && pwd)"
JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
if [ -z "$JAVA_BIN" ] && ! command -v javac >/dev/null 2>&1 && [ -x "$HOME/.cache/oasis-build/jdk17/bin/javac" ]; then
  JAVA_BIN="$HOME/.cache/oasis-build/jdk17/bin/"
fi
LIBS="${LIBS:-$HOME/.cache/oasis-build/libs}"
CP="$(ls "$LIBS"/*.jar | tr '\n' ':')"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "== javac (core + lwjgl3, -Xlint:all) =="
mapfile -t SRC < <(find "$REPO/core/src" "$REPO/lwjgl3/src" -name '*.java')
"${JAVA_BIN}javac" -encoding UTF-8 -Xlint:all --release 17 -cp "$CP" -d "$TMP/game" "${SRC[@]}"
echo "${#SRC[@]} files, 0 errors"

echo "== headless regression =="
"${JAVA_BIN}javac" -encoding UTF-8 --release 17 -nowarn -cp "$CP$TMP/game" -d "$TMP/test" "$HERE/HeadlessRegression.java"
"${JAVA_BIN}java" -Djava.awt.headless=true -cp "$CP$TMP/game:$TMP/test" com.WOA.Oasis.save.HeadlessRegression "$REPO/core/assets"

echo "== asset check =="
python3 "$HERE/check_assets.py"
