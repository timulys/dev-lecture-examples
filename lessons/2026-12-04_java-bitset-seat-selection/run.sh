#!/bin/sh
set -eu

project_dir=$(CDPATH='' cd "$(dirname "$0")" && pwd)
classes_dir=$(mktemp -d "${TMPDIR:-/tmp}/seat-bits-classes.XXXXXX")
trap 'rm -rf "$classes_dir"' EXIT HUP INT TERM

mode=${1:-preview}
javac --release 17 -encoding UTF-8 -d "$classes_dir" \
    "$project_dir"/src/main/java/lecture/*.java
if [ "$mode" = test ]; then
    javac --release 17 -encoding UTF-8 -cp "$classes_dir" -d "$classes_dir" \
        "$project_dir"/src/test/java/lecture/*.java
    java -Dfile.encoding=UTF-8 -cp "$classes_dir" lecture.SeatBitsTest
else
    java -Dfile.encoding=UTF-8 -cp "$classes_dir" lecture.SeatLesson "$mode"
fi
