#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "$0")"
orders=target/lecture/orders.log
stock=target/lecture/stock.log
base=http://127.0.0.1:28931

case ${1:-} in
    local|plain|traced|check-cleanup) mode=$1 ;;
    *)
        printf 'Usage: ./lecture.sh {local|plain|traced|check-cleanup}\n' >&2
        exit 2
        ;;
esac

temp=$(mktemp)
trap 'rm -f "$temp"' EXIT

if [[ $mode == check-cleanup ]]; then
    if ./mvnw -B -Dtest=RequestIdFilterTest test > "$temp" 2>&1; then
        grep -E 'Tests run:|BUILD SUCCESS' "$temp" | tail -2
    else
        tail -30 "$temp"
        exit 1
    fi
    exit 0
fi

if [[ ! -f $orders || ! -f $stock ]]; then
    printf 'Start both servers with the log redirections in README.md.\n' >&2
    exit 1
fi

send() {
    status=$(curl -sS --max-time 10 -D "$temp" -o /dev/null -w '%{http_code}' "$base/$1")
    id=$(awk 'tolower($1) == "x-request-id:" { sub(/\r$/, "", $2); print $2 }' "$temp")
    printf 'GET /%s → HTTP %s\n' "$1" "$status"
    if [[ $status != "$2" || -z $id ]]; then
        printf 'Expected HTTP %s with an X-Request-Id header.\n' "$2" >&2
        exit 1
    fi
}

show_order_logs() {
    printf 'X-Request-Id: %s\n' "$id"
    awk -v id="$id" 'index($0, "requestId=" id " ") {
        sub(/^.*requestId=/, "")
        sub(/ traceId=[^]]*] /, "  ")
        if ($0 ~ /order request|checking order|accepted=|address missing/) print "  " $0
    }' "$orders"
}

if [[ $mode == local ]]; then
    send orders/41 200
    show_order_logs
    send orders/42 422
    show_order_logs
    exit 0
fi

request=orders/43/stock
forwarded=true
if [[ $mode == plain ]]; then
    request+='?traced=false'
    forwarded=false
fi

# Only inspect inventory log lines written during this request.
stock_start=$(wc -l < "$stock")
send "$request" 502
order_line=$(awk -v id="$id" 'index($0, "requestId=" id " ") && /stock returned status=503/' "$orders" | tail -1)
stock_line=$(awk -v start="$stock_start" -v forwarded="$forwarded" 'NR > start && index($0, "stock request=43 traceparentPresent=" forwarded)' "$stock" | tail -1)
if [[ -z $order_line || -z $stock_line ]]; then
    printf 'Expected log lines for the order and inventory request.\n' >&2
    exit 1
fi

order_trace=$(sed -nE 's/.* traceId=([^ ]+).*/\1/p' <<< "$order_line")
stock_trace=$(sed -nE 's/.* traceId=([^ ]+).*/\1/p' <<< "$stock_line")
stock_id=$(sed -nE 's/.*requestId=([^ ]+).*/\1/p' <<< "$stock_line")
printf 'orders  requestId=%s\n  traceId=%s\n' "$id" "$order_trace"
printf 'stock   requestId=%s\n  traceId=%s\n' "$stock_id" "$stock_trace"
printf 'stock   traceparentPresent=%s · HTTP 503\n' "$forwarded"

[[ -n $order_trace && -n $stock_trace && -n $stock_id && $id != "$stock_id" ]]
if [[ $mode == plain ]]; then
    [[ $order_trace != "$stock_trace" ]]
else
    [[ $order_trace == "$stock_trace" ]]
fi
