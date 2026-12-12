#!/usr/bin/env bash
# Biên dịch và chạy game (cần JDK 8 trở lên). Chạy từ thư mục gốc của dự án.
set -e
mkdir -p bin
javac -encoding UTF-8 -d bin $(find src -name '*.java')
java -cp bin game.Launcher
