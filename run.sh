#!/bin/sh
# macOS / Linux: 컴파일 후 실행
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java") || exit 1
java -cp out ledger.Main "$@"
