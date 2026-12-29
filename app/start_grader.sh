#!/usr/bin/env bash
# Builds and runs the Sprints AI Grader API container.
# Run from the app/ directory. Requires Docker Engine or Docker Desktop.
set -euo pipefail

IMAGE="sprints-ai-grader:2.0.0"
CONTAINER="sprints-grader"

echo "== 1. build the image =="
docker build -t "$IMAGE" .

echo "== 2. show the image size (quality bar: under 250MB) =="
docker image inspect "$IMAGE" --format '{{.Size}}' | awk '{printf "%.1f MB\n", $1/1024/1024}'
docker images "$IMAGE"

echo "== 3. remove any previous container with the same name =="
docker rm -f "$CONTAINER" 2>/dev/null || true

echo "== 4. run in the foreground once, to show live console logging =="
echo "   (press Ctrl+C after you have seen the startup log, or wait 20s)"
docker run --rm --name "${CONTAINER}-fg" -p 8080:8080 "$IMAGE" &
FG_PID=$!
sleep 20
docker stop "${CONTAINER}-fg" >/dev/null 2>&1 || true
wait "$FG_PID" 2>/dev/null || true

echo "== 5. run detached =="
docker run -d --name "$CONTAINER" -p 8080:8080 "$IMAGE"

echo "== 6. wait for the daemon to report healthy (quality bar: under 15s) =="
for i in $(seq 1 30); do
  STATUS=$(docker inspect --format '{{.State.Health.Status}}' "$CONTAINER" 2>/dev/null || echo starting)
  echo "  ${i}s: $STATUS"
  [ "$STATUS" = "healthy" ] && break
  sleep 1
done

echo "== 7. prove the API answers =="
curl -s http://localhost:8080/health; echo
curl -s -o /dev/null -w 'POST /api/v1/grade without a token -> HTTP %{http_code}\n' \
  -X POST http://localhost:8080/api/v1/grade -H 'Content-Type: application/json' -d '{}'

echo
echo "Container is running as: docker exec $CONTAINER id"
echo "Logs: docker logs -f $CONTAINER"
echo "Stop: docker rm -f $CONTAINER"
