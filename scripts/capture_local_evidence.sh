#!/usr/bin/env bash
# Runs the Node stand-in and captures real responses for every contract case.
# This is the evidence used in the report. It is NOT a Docker or REST Assured run.
set -u
BASE=${BASE:-http://localhost:8080}
TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJzcHJpbnRzLXRlc3QiLCJyb2xlIjoicWEifQ.standin-signature"
OUT=evidence/local_run.txt
: > "$OUT"

echo "### health" | tee -a "$OUT"
curl -s -w '\nHTTP %{http_code} in %{time_total}s\n' "$BASE/health" | tee -a "$OUT"

echo "### grade, valid payload (first record of the 50)" | tee -a "$OUT"
FIRST=$(python3 -c "import json;print(json.dumps(json.load(open('stand-in/student_submissions_mock_data.json'))[0]))")
curl -s -w '\nHTTP %{http_code} in %{time_total}s\n' -X POST "$BASE/api/v1/grade" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d "$FIRST" | tee -a "$OUT"

echo "### grade, missing required fields" | tee -a "$OUT"
curl -s -w '\nHTTP %{http_code} in %{time_total}s\n' -X POST "$BASE/api/v1/grade" \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"student_id":"SPR-10001"}' | tee -a "$OUT"

echo "### grade, no bearer token" | tee -a "$OUT"
curl -s -w '\nHTTP %{http_code} in %{time_total}s\n' -X POST "$BASE/api/v1/grade" \
  -H 'Content-Type: application/json' -d "$FIRST" | tee -a "$OUT"

echo "### all 50 payloads" | tee -a "$OUT"
python3 - "$BASE" "$TOKEN" "$OUT" <<'PY'
import json, sys, time, urllib.request
base, token, out = sys.argv[1], sys.argv[2], sys.argv[3]
rows = json.load(open('stand-in/student_submissions_mock_data.json'))
ok = 0; fails = []; times = []
for r in rows:
    body = json.dumps(r).encode()
    req = urllib.request.Request(base + '/api/v1/grade', data=body,
        headers={'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token})
    t0 = time.time()
    try:
        with urllib.request.urlopen(req) as resp:
            data = json.loads(resp.read())
            dt = (time.time() - t0) * 1000
            times.append(dt)
            assert resp.status == 200
            assert 'score' in data and 'feedback' in data and 'summary' in data['feedback']
            ok += 1
    except Exception as e:
        fails.append((r.get('student_id'), repr(e)))
line = f"graded={ok} failed={len(fails)} max_ms={max(times):.1f} mean_ms={sum(times)/len(times):.1f} total_s={sum(times)/1000:.2f}"
print(line)
open(out, 'a').write(line + '\n')
for f in fails:
    open(out, 'a').write(f"FAIL {f}\n")
PY
