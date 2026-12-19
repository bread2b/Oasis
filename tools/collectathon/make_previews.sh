#!/usr/bin/env bash
# 批6 预览图：编译游戏代码 + 预览工具，输出小岛场景预览与收藏品总览。
# 用法：tools/collectathon/make_previews.sh [输出目录]   （默认 docs/preview/）
# 环境：JAVA_HOME 或 PATH 里有 JDK 17+；GDX_JAR 指向 gdx-1.14.0.jar（默认 $HOME/.cache/oasis-build/libs/gdx-1.14.0.jar，
#       找不到时尝试 Gradle 缓存）。中间产物放在临时目录，不进仓库。
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
REPO="$(cd "$HERE/../.." && pwd)"
OUT="${1:-$REPO/docs/preview}"

JAVA_BIN="${JAVA_HOME:+$JAVA_HOME/bin/}"
if [ -z "$JAVA_BIN" ] && ! command -v javac >/dev/null 2>&1 && [ -x "$HOME/.cache/oasis-build/jdk17/bin/javac" ]; then
  JAVA_BIN="$HOME/.cache/oasis-build/jdk17/bin/"
fi
GDX_JAR="${GDX_JAR:-$HOME/.cache/oasis-build/libs/gdx-1.14.0.jar}"
if [ ! -f "$GDX_JAR" ]; then
  GDX_JAR="$(find "$HOME/.gradle/caches" -name 'gdx-1.14.0.jar' 2>/dev/null | head -1 || true)"
fi
[ -f "$GDX_JAR" ] || { echo "gdx-1.14.0.jar not found; set GDX_JAR" >&2; exit 1; }

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
"${JAVA_BIN}javac" -encoding UTF-8 --release 17 -nowarn -cp "$GDX_JAR" -d "$TMP" \
  $(find "$REPO/core/src/main/java" -name '*.java') "$HERE/IslandPreview.java" "$HERE/CollectiblesOverview.java"
mkdir -p "$OUT"
"${JAVA_BIN}java" -Djava.awt.headless=true -cp "$TMP:$GDX_JAR" IslandPreview "$REPO/core/assets" "$OUT/island-preview.png"
"${JAVA_BIN}java" -Djava.awt.headless=true -cp "$TMP:$GDX_JAR" CollectiblesOverview "$REPO/core/assets" "$OUT/collectibles-overview.png"
