#!/bin/sh
set -eu

cd -- "$(dirname -- "$0")"

case "${1:-}" in
  test)
    exec mvn -B test
    ;;
  build)
    exec mvn -B -DskipTests package
    ;;
  serve)
    exec java -jar target/bff-orders-1.0.0.jar --lesson.mobile-summary=false
    ;;
  serve-with-summary)
    exec java -jar target/bff-orders-1.0.0.jar --lesson.mobile-summary=true
    ;;
  *)
    printf 'Usage: %s {test|build|serve|serve-with-summary}\n' "$0" >&2
    exit 2
    ;;
esac
