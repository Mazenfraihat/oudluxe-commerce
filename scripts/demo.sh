#!/usr/bin/env bash
set -euo pipefail

ORDER_URL="${ORDER_URL:-http://localhost:8081}"
INVENTORY_URL="${INVENTORY_URL:-http://localhost:8082}"
NOTIFICATION_LOG="${NOTIFICATION_LOG:-}"

pretty() {
  if command -v jq >/dev/null 2>&1; then jq .; else python3 -m json.tool; fi
}

field() {
  python3 -c "import json,sys; print(json.load(sys.stdin)['$1'])"
}

section() {
  printf '\n=== %s ===\n' "$1"
}

call() {
  local method="$1" url="$2" body="${3:-}"
  local response status
  if [ -n "$body" ]; then
    response=$(curl -s -w '\n%{http_code}' -X "$method" "$url" -H 'Content-Type: application/json' -d "$body")
  else
    response=$(curl -s -w '\n%{http_code}' -X "$method" "$url")
  fi
  status=$(printf '%s' "$response" | tail -n 1)
  printf 'HTTP %s\n' "$status" >&2
  printf '%s' "$response" | sed '$d'
}

show() {
  local body
  body=$(call "$@")
  printf '%s\n' "$body" | pretty
}

order_json() {
  printf '{"customerEmail":"%s","channel":"%s","items":[{"sku":"%s","quantity":%s}]}' "$1" "$2" "$3" "$4"
}

wait_for_final_status() {
  local id="$1" status="PENDING" attempt
  for attempt in $(seq 1 100); do
    status=$(curl -s "$ORDER_URL/api/v1/orders/$id" | field status)
    [ "$status" != "PENDING" ] && break
    sleep 0.2
  done
  printf '%s' "$status"
}

place_and_report() {
  local body="$1" response id
  response=$(call POST "$ORDER_URL/api/v1/orders" "$body")
  printf '%s\n' "$response" | pretty
  id=$(printf '%s' "$response" | field id)
  printf 'Final status of %s: %s\n' "$id" "$(wait_for_final_status "$id")"
}

section "1. Products priced in JOD (Frankfurter rate, USD fallback if the API is down)"
show GET "$ORDER_URL/api/v1/products?currency=JOD"

section "2. ONLINE order: 2 x OUD-AMBER"
online=$(call POST "$ORDER_URL/api/v1/orders" "$(order_json layla@example.com ONLINE OUD-AMBER 2)")
printf '%s\n' "$online" | pretty
online_id=$(printf '%s' "$online" | field id)

section "3. Status of that order (PENDING until Kafka has done its work, usually CONFIRMED by now)"
show GET "$ORDER_URL/api/v1/orders/$online_id"
printf 'Final status: %s\n' "$(wait_for_final_status "$online_id")"
show GET "$ORDER_URL/api/v1/orders/$online_id"

section "4. WHOLESALE order of 12 x MUSK-WHITE (25 percent off 300.00 = 225.00)"
place_and_report "$(order_json shop@example.com WHOLESALE MUSK-WHITE 12)"

section "5. WHOLESALE order of 11 x MUSK-WHITE (below the 12-unit minimum, expect 400)"
show POST "$ORDER_URL/api/v1/orders" "$(order_json shop@example.com WHOLESALE MUSK-WHITE 11)"

section "6. Two simultaneous orders for the last CAR-OUD (exactly one wins)"
first=$(mktemp)
second=$(mktemp)
curl -s -X POST "$ORDER_URL/api/v1/orders" -H 'Content-Type: application/json' \
  -d "$(order_json first@example.com ONLINE CAR-OUD 1)" > "$first" &
curl -s -X POST "$ORDER_URL/api/v1/orders" -H 'Content-Type: application/json' \
  -d "$(order_json second@example.com ONLINE CAR-OUD 1)" > "$second" &
wait
for file in "$first" "$second"; do
  id=$(field id < "$file")
  printf 'Order %s: %s\n' "$id" "$(wait_for_final_status "$id")"
done
rm -f "$first" "$second"

section "7. Stock after the orders above"
show GET "$INVENTORY_URL/api/v1/stock"

section "8. Restock CAR-OUD with 10 units"
show POST "$INVENTORY_URL/api/v1/stock/CAR-OUD/restock" '{"quantity":10}'

section "9. Hostinger order-created webhook"
webhook='{"type":"order.created","data":{"id":"hst-1001","customer":{"email":"nour@example.com","name":"Nour Haddad"},"line_items":[{"sku":"MUSK-WHITE","quantity":3}]}}'
hostinger=$(call POST "$ORDER_URL/api/v1/webhooks/hostinger" "$webhook")
printf '%s\n' "$hostinger" | pretty
hostinger_id=$(printf '%s' "$hostinger" | field id)
printf 'Final status of %s: %s\n' "$hostinger_id" "$(wait_for_final_status "$hostinger_id")"

if [ -n "$NOTIFICATION_LOG" ]; then
  section "10. What notification-service logged"
  sleep 1
  grep -E 'EMAIL to|ALERT owner' "$NOTIFICATION_LOG" | sed -E 's/^.*(EMAIL to|ALERT owner)/\1/'
fi
