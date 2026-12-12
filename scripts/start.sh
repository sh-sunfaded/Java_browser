#!/usr/bin/env bash
# Java 問題集 — Linux / macOS 用ランチャー
# 使い方: ./start.sh [--port 8080] [--no-browser]
set -euo pipefail

MIN_JAVA=17
PORT=8080
OPEN_BROWSER=1
while [ $# -gt 0 ]; do
  case "$1" in
    --port) PORT="${2:?--port にはポート番号が必要です}"; shift 2 ;;
    --no-browser) OPEN_BROWSER=0; shift ;;
    -h|--help) sed -n '2,3p' "$0"; exit 0 ;;
    *) echo "不明なオプション: $1" >&2; exit 2 ;;
  esac
done

die() { printf '\nエラー: %s\n' "$*" >&2; exit 1; }

BASE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$BASE/lib/java-browser.jar"
PROBLEMS="$BASE/problems"
[ -f "$JAR" ] && [ -d "$PROBLEMS" ] || die "lib/java-browser.jar か problems/ が見つかりません。配布フォルダごと展開してください。"

# java を探す: JAVA_HOME → PATH
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA="$JAVA_HOME/bin/java"
elif command -v java >/dev/null 2>&1; then
  JAVA="$(command -v java)"
else
  die "Java (JDK $MIN_JAVA 以上) が見つかりません。JDK をインストールするか、JAVA_HOME を設定してください。"
fi

# バージョンとコンパイラ (jdk.compiler) を確認
VERSION="$("$JAVA" -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.specification\.version = //p' | head -n1)"
[ -n "$VERSION" ] || die "Java のバージョンを判定できませんでした: $JAVA"
[ "${VERSION%%.*}" -ge "$MIN_JAVA" ] 2>/dev/null || die "Java $VERSION が見つかりましたが、JDK $MIN_JAVA 以上が必要です。"
"$JAVA" --list-modules 2>/dev/null | grep -q '^jdk\.compiler' \
  || die "この Java にはコンパイラ (javac) が含まれていません (JRE です)。JDK をインストールしてください。"

# 使用中なら次の空きポートを探す
port_busy() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }
START_PORT=$PORT
while port_busy "$PORT"; do
  PORT=$((PORT + 1))
  [ "$PORT" -lt $((START_PORT + 20)) ] || die "空いているポートが見つかりません。--port で指定してください。"
done
[ "$PORT" = "$START_PORT" ] || echo "ポート $START_PORT は使用中のため、$PORT を使います。"

URL="http://localhost:$PORT/"
if [ "$OPEN_BROWSER" = 1 ]; then
  (
    for _ in $(seq 1 150); do
      if port_busy "$PORT"; then
        if command -v xdg-open >/dev/null 2>&1; then xdg-open "$URL" >/dev/null 2>&1 || true
        elif command -v open >/dev/null 2>&1; then open "$URL" || true
        fi
        exit 0
      fi
      sleep 0.2
    done
  ) &
fi

cd "$BASE"
exec "$JAVA" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 \
  -jar "$JAR" --port "$PORT" --problems "$PROBLEMS"
