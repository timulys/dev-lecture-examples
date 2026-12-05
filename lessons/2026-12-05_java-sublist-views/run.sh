#!/bin/sh
set -eu

project_dir=$(CDPATH='' cd "$(dirname "$0")" && pwd)
classes_dir=$(mktemp -d "${TMPDIR:-/tmp}/list-view-classes.XXXXXX")
trap 'rm -rf "$classes_dir"' EXIT HUP INT TERM
java_cmd=java
javac_cmd=javac
if [ -n "${JAVA_HOME:-}" ]; then
    java_cmd="$JAVA_HOME/bin/java"
    javac_cmd="$JAVA_HOME/bin/javac"
fi

mode=${1:-preview}
"$javac_cmd" --release 21 -encoding UTF-8 -d "$classes_dir" \
    "$project_dir"/src/main/java/lecture/*.java
if [ "$mode" = test ]; then
    "$javac_cmd" --release 21 -encoding UTF-8 -cp "$classes_dir" -d "$classes_dir" \
        "$project_dir"/src/test/java/lecture/*.java
    "$java_cmd" -cp "$classes_dir" lecture.ListViewTest
else
    "$java_cmd" -cp "$classes_dir" lecture.ListViewLesson "$mode"
fi
