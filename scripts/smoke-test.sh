#!/usr/bin/env bash
# End-to-end smoke test against a running MediCare API (or the web origin that proxies /api).
# Usage: MEDICARE_DEMO_PASSWORD=... scripts/smoke-test.sh https://host
set -euo pipefail
BASE="${1:?usage: smoke-test.sh <BASE_URL>}"; BASE="${BASE%/}"
PW="${MEDICARE_DEMO_PASSWORD:?set MEDICARE_DEMO_PASSWORD}"
PASS=0; FAIL=0
ok(){ echo "  PASS  $1"; PASS=$((PASS+1)); }
bad(){ echo "  FAIL  $1"; FAIL=$((FAIL+1)); }
check(){ [ "$2" = "$3" ] && ok "$1" || bad "$1 (expected $3, got $2)"; }
code(){ curl -s -o /dev/null -w '%{http_code}' --max-time 90 "$@"; }
jget(){ python3 -c "import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1]))" "$1"; }
login(){ curl -s --max-time 90 -X POST "$BASE/api/v1/auth/login" -H 'Content-Type: application/json' -d "{\"email\":\"$1\",\"password\":\"$PW\"}"; }

echo "== $BASE"
check "health" "$(code "$BASE/actuator/health")" 200 || true
check "specialties public" "$(code "$BASE/api/v1/specialties")" 200
PL=$(login patient@medicare.local); PT=$(echo "$PL" | jget "d['accessToken']"); PR=$(echo "$PL" | jget "d['refreshToken']")
[ -n "$PT" ] && ok "patient login" || bad "patient login"
DL=$(login doctor@medicare.local); DT=$(echo "$DL" | jget "d['accessToken']"); [ -n "$DT" ] && ok "doctor login" || bad "doctor login"
AL=$(login admin@medicare.local); AT=$(echo "$AL" | jget "d['accessToken']"); [ -n "$AT" ] && ok "admin login" || bad "admin login"
check "bad password rejected" "$(code -X POST "$BASE/api/v1/auth/login" -H 'Content-Type: application/json' -d '{"email":"patient@medicare.local","password":"wrong-password-1"}')" 401
check "no token rejected" "$(code "$BASE/api/v1/patients/me")" 401
RF=$(curl -s -X POST "$BASE/api/v1/auth/refresh" -H 'Content-Type: application/json' -d "{\"refreshToken\":\"$PR\"}" | jget "d['accessToken']")
[ -n "$RF" ] && ok "refresh token" || bad "refresh token"
check "patient cannot use admin API" "$(code "$BASE/api/v1/admin/dashboard" -H "Authorization: Bearer $PT")" 403
check "admin dashboard" "$(code "$BASE/api/v1/admin/dashboard" -H "Authorization: Bearer $AT")" 200
# --- booking flow: pick a doctor with free slots, book, conflict, reschedule, cancel ---
DOCS=$(curl -s --max-time 90 "$BASE/api/v1/doctors?size=20")
DID=$(echo "$DOCS" | jget "d['content'][0]['id']")
[ -n "$DID" ] && ok "doctor search" || bad "doctor search"
SLOTS=$(curl -s --max-time 90 "$BASE/api/v1/doctors/$DID/slots")
N=$(echo "$SLOTS" | jget "len(d['slots'])")
[ "${N:-0}" -ge 3 ] && ok "slots available ($N)" || bad "slots available ($N)"
S1=$(echo "$SLOTS" | jget "d['slots'][-1]['startAt']")
S2=$(echo "$SLOTS" | jget "d['slots'][-2]['startAt']")
BK=$(curl -s --max-time 90 -w '\n%{http_code}' -X POST "$BASE/api/v1/appointments" -H "Authorization: Bearer $PT" -H 'Content-Type: application/json' -d "{\"doctorId\":\"$DID\",\"startAt\":\"$S1\",\"reason\":\"Smoke test booking\"}")
check "book appointment" "$(echo "$BK" | tail -1)" 201
AID=$(echo "$BK" | sed '$d' | jget "d['id']")
ML=$(login mariam.ali@medicare.local); MT=$(echo "$ML" | jget "d['accessToken']")
check "double booking blocked (409)" "$(code -X POST "$BASE/api/v1/appointments" -H "Authorization: Bearer $MT" -H 'Content-Type: application/json' -d "{\"doctorId\":\"$DID\",\"startAt\":\"$S1\",\"reason\":\"Conflict\"}")" 409
check "reschedule appointment" "$(code -X POST "$BASE/api/v1/appointments/$AID/reschedule" -H "Authorization: Bearer $PT" -H 'Content-Type: application/json' -d "{\"newStartAt\":\"$S2\",\"reason\":\"Smoke test\"}")" 200
check "cancel appointment" "$(code -X POST "$BASE/api/v1/appointments/$AID/cancel" -H "Authorization: Bearer $PT" -H 'Content-Type: application/json' -d '{"reason":"Smoke test cleanup"}')" 200
check "patient lists appointments" "$(code "$BASE/api/v1/appointments" -H "Authorization: Bearer $PT")" 200
check "doctor lists appointments" "$(code "$BASE/api/v1/appointments" -H "Authorization: Bearer $DT")" 200
check "notifications" "$(code "$BASE/api/v1/notifications" -H "Authorization: Bearer $PT")" 200
echo "== done: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
