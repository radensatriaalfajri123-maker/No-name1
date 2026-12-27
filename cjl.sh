#!/bin/sh
# ./cjl.sh              -> terminal CJL
# ./cjl.sh run file.cjl -> jalankan file
here=$(pwd)
cd "$(dirname "$0")" || exit 1
javac -encoding UTF-8 -d build-cli core/com/cjl/*.java && java -cp build-cli com.cjl.Shell "$here" "$@"
