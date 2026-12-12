#!/usr/bin/env bash
# 配布物 (Windows 用 .zip / Linux 用 .tar.gz) を dist/ に作る。
# 必要: sbt, JDK 17+, Go 1.21+ (Windows 用 .exe のクロスコンパイル), NSIS (makensis, インストーラー用)
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."

VERSION="$(sed -n 's/^ThisBuild \/ version *:= *"\(.*\)"/\1/p' build.sbt)"
NAME="java-browser-$VERSION"
OUT=dist
rm -rf "$OUT"; mkdir -p "$OUT"

echo "==> JAR をビルド (sbt server/assembly)"
sbt -batch server/assembly
JAR=server/target/scala-3*/java-browser.jar
JAR="$(ls $JAR)"

stage() { # stage <dir> : 共通ファイルを配置
  mkdir -p "$1/lib"
  cp "$JAR" "$1/lib/java-browser.jar"
  cp -r problems "$1/problems"
  cp LICENSE "$1/"
  cp scripts/README-dist.txt "$1/README.txt"
}

echo "==> Linux 用 (.sh)"
L="$OUT/$NAME-linux"; stage "$L"
cp scripts/start.sh "$L/start.sh"; chmod +x "$L/start.sh"
tar -C "$OUT" -czf "$OUT/$NAME-linux.tar.gz" "$(basename "$L")"

echo "==> Windows 用 (.exe)"
W="$OUT/$NAME-windows"; stage "$W"
(cd launcher && GOOS=windows GOARCH=amd64 CGO_ENABLED=0 go build -trimpath -ldflags "-s -w" -o "../$W/java-browser.exe" .)
(cd "$OUT" && rm -f "$NAME-windows.zip" && python3 -c "
import shutil,sys; shutil.make_archive('$NAME-windows','zip','.','$(basename "$W")')")

echo "==> Windows 用インストーラー (setup.exe, JDK が無ければ導入する)"
command -v makensis >/dev/null 2>&1 || { echo "makensis (NSIS) が必要です: apt install nsis" >&2; exit 1; }
cp installer/install-jdk.ps1 "$W/install-jdk.ps1"
makensis -V2 -INPUTCHARSET UTF8 -DVERSION="$VERSION" -DSRC="$PWD/$W" -DOUT="$PWD/$OUT/$NAME-windows-setup.exe" installer/installer.nsi
rm "$W/install-jdk.ps1"

echo "==> できあがり"
ls -lh "$OUT"/*.tar.gz "$OUT"/*.zip "$OUT"/*-setup.exe
