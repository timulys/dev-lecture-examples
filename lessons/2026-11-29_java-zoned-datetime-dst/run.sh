#!/bin/sh
set -eu
cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ]; then
    java="$JAVA_HOME/bin/java"
    javac="$JAVA_HOME/bin/javac"
else
    java=java
    javac=javac
fi

case "$#" in
    0) set -- demo ;;
    1) ;;
    *) printf '%s\n' '사용법 ./run.sh [demo|test|예제 이름]' >&2; exit 2 ;;
esac
mkdir -p build/classes
"$javac" --release 21 -encoding UTF-8 -d build/classes src/TimeZoneLesson.java src/LessonChecks.java
case "$1" in
    test) exec "$java" -cp build/classes LessonChecks ;;
    *) exec "$java" -cp build/classes TimeZoneLesson "$1" ;;
esac
