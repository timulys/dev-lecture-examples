#!/bin/sh
set -eu

cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ]; then
    javac="$JAVA_HOME/bin/javac"
    java="$JAVA_HOME/bin/java"
else
    javac=javac
    java=java
fi

build=$(mktemp -d "${TMPDIR:-/tmp}/java-type-rules.XXXXXX")
trap 'rm -rf "$build"' EXIT
mkdir -p "$build/classes" "$build/reject"

compile() {
    "$javac" --release 21 -encoding UTF-8 -Xlint:all -Werror \
        -d "$build/classes" src/main/java/lecture/TypeRules.java
}

reject() {
    "$javac" --release 21 -encoding UTF-8 -cp "$build/classes" \
        -d "$build/reject" "$@"
}

check_rejected() {
    file=$1
    expected_line=$2
    expected_error=$3
    if reject -XDrawDiagnostics "compile-errors/$file.java" > "$build/diagnostic" 2>&1; then
        printf '%s\n' "컴파일 실패가 필요합니다: $file" >&2
        exit 1
    fi
    cat "$build/diagnostic"
    grep -E "^$file\.java:$expected_line:[0-9]+: $expected_error" "$build/diagnostic" >/dev/null
}

case "${1:-}" in
    array|read|write|copy)
        compile
        "$java" -cp "$build/classes" lecture.TypeRules "$1"
        ;;
    bad-list|bad-extends|bad-super|bad-copy)
        compile
        case "$1" in
            bad-list) file=ListAssignment ;;
            bad-extends) file=ExtendsWrite ;;
            bad-super) file=SuperRead ;;
            bad-copy) file=WrongCopy ;;
        esac
        reject "compile-errors/$file.java"
        ;;
    test)
        compile
        "$javac" --release 21 -encoding UTF-8 -Xlint:all -Werror \
            -cp "$build/classes" -d "$build/classes" \
            src/test/java/lecture/TypeRulesTest.java
        "$java" -cp "$build/classes" lecture.TypeRulesTest
        check_rejected ListAssignment 10 compiler.err.prob.found.req
        check_rejected ExtendsWrite 8 compiler.err.cant.apply.symbol
        check_rejected SuperRead 8 compiler.err.prob.found.req
        check_rejected WrongCopy 11 compiler.err.cant.apply.symbol
        printf '%s\n' '의도한 컴파일 실패 네 건 확인'
        ;;
    *)
        printf '%s\n' '사용법 ./run.sh array|read|write|copy|bad-list|bad-extends|bad-super|bad-copy|test' >&2
        exit 2
        ;;
esac
