#!/bin/sh
set -eu
cd "$(dirname "$0")"

case "${1:-}" in
    mixed|html|text|title|test) ;;
    *) printf '%s\n' 'Usage: ./run.sh {mixed|html|text|title|test}' >&2; exit 2 ;;
esac

mkdir -p build/classes
javac --release 17 -encoding UTF-8 -d build/classes src/ReportDemo.java

if [ "$1" = test ]; then
    javac --release 17 -encoding UTF-8 -cp build/classes -d build/classes \
        test/ReportDemoTest.java
    exec java -cp build/classes ReportDemoTest
fi

exec java -cp build/classes ReportDemo "$1"
