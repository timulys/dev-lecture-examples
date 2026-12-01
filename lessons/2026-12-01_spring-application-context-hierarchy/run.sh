#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
if [ "$#" -ne 1 ]; then
    printf '%s\n' '사용법: ./run.sh share|shadow|desk|type|flat|test' >&2
    exit 2
fi
./mvnw -q -B -Dstyle.color=never compile org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
java_cmd=java
if [ -n "${JAVA_HOME:-}" ]; then
    java_cmd="$JAVA_HOME/bin/java"
fi
exec "$java_cmd" -Dfile.encoding=UTF-8 -cp "target/classes:$(cat target/runtime-classpath.txt)" lecture.ContextHierarchyLesson "$1"
