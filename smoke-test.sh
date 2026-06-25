#!/usr/bin/env bash
set -euo pipefail
BASE="${BASE:-http://127.0.0.1:8080}"

curl -fsS "$BASE/health"
curl -fsS "$BASE/catalog/search?q=chair"
curl -fsS "$BASE/catalog/view?id=P1001"
curl -fsS "$BASE/orders/view?id=O1001&user=bob"
curl -fsS "$BASE/admin/users?role=admin"
curl -fsS "$BASE/debug/error" || true

echo "Smoke test completed"
