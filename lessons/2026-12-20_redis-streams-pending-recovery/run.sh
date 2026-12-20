#!/bin/sh
set -eu
cd "$(dirname "$0")"
mode=${1:-verify}
case "$mode" in
  normal|recover|duplicate|verify) ;;
  *) printf 'Usage: %s [normal|recover|duplicate|verify]\n' "$0" >&2; exit 2 ;;
esac

./mvnw -B -ntp clean package
container=$(docker run --rm -d -p 127.0.0.1::6379 redis:7.4.7-alpine)
cleanup() { docker stop "$container" >/dev/null 2>&1 || true; }
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
attempt=0
until docker exec "$container" redis-cli ping 2>/dev/null | grep -qx PONG; do
  attempt=$((attempt + 1))
  if [ "$attempt" -ge 30 ]; then
    docker logs "$container" >&2
    exit 1
  fi
  sleep 1
done
address=$(docker port "$container" 6379/tcp)
docker exec "$container" redis-server --version
java -Djava.awt.headless=true -jar target/redis-streams-1.0.0.jar "redis://$address" "$mode"
