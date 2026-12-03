#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"

if [[ $# -ne 1 ]]; then
    printf '사용법: ./run.sh preview|fixed|variable|negative|test\n' >&2
    exit 2
fi

mode="$1"
classes="$(mktemp -d)"
trap 'rm -rf -- "$classes"' EXIT

javac --release 17 -encoding UTF-8 -d "$classes" src/main/java/lecture/*.java
if [[ "$mode" == test ]]; then
    javac --release 17 -encoding UTF-8 -cp "$classes" -d "$classes" src/test/java/lecture/*.java
    java -cp "$classes" lecture.SlidingWindowsTest
else
    java -cp "$classes" lecture.WindowLesson "$mode"
fi
