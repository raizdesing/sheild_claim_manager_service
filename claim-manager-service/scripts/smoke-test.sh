#!/usr/bin/env bash
set -euo pipefail
API="${API:-http://localhost:8080/api/claim-manager}"
INTERNAL="${INTERNAL:-http://localhost:8082/internal/claim-manager}"
post(){ curl --fail-with-body -sS -H 'Content-Type: application/json' -d "$2" "$1"; }
claim=$(post "$API/set_claim" '{"policy_id":"POL-1001","claim_description":"Local smoke test"}')
echo "$claim"
id=$(python3 -c 'import json,sys;print(json.load(sys.stdin)["claim_id"])' <<< "$claim")
image="IMG-$id"
post "$INTERNAL/validate_claim_id" "{\"claim_id\":\"$id\"}"; echo
post "$INTERNAL/register_image_id" "{\"claim_id\":\"$id\",\"image_id\":\"$image\"}"; echo
payload="{\"image_id\":\"$image\",\"assessment_id\":\"A-$id\",\"assessment_status\":\"Completed\",\"version\":1,\"review_required\":true}"
post "$INTERNAL/ai_result_to_claim_manager" "$payload"; echo
post "$INTERNAL/ai_result_to_claim_manager" "$payload"; echo
post "$API/update_claim_status" "{\"claim_id\":\"$id\",\"claim_status\":\" PROCESSED \",\"reason\":\"Reviewed locally\",\"expected_status_version\":3}"; echo
post "$API/get_claim_status" "{\"claim_id\":\"$id\"}"; echo
history=$(post "$API/get_claim_status_history" "{\"claim_id\":\"$id\"}")
echo "$history"
python3 -c 'import json,sys; h=json.load(sys.stdin); assert [x["new_status"] for x in h]==["pending","active","under_review","processed"]; print("Smoke test passed")' <<< "$history"
