#!/bin/sh
# macOS / Linux: 자동 테스트 실행
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
javac -encoding UTF-8 -d out $(find src test -name "*.java") || exit 1
java -cp out ledger.AccountBookTest
