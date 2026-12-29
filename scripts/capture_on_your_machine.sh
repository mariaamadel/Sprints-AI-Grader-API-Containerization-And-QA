#!/usr/bin/env bash
# Runs the three things this machine cannot run: the container build, the REST Assured suite and
# the Postman collection. Everything it prints is real output from your machine.
set -uo pipefail
OUT="$(dirname "$0")/../evidence/on_your_machine_$(date +%Y%m%d_%H%M%S).log"
mkdir -p "$(dirname "$OUT")"
exec > >(tee "$OUT") 2>&1

echo "== environment =="
docker --version; java -version; mvn -v | head -3

echo "== 1. build and run the container =="
( cd "$(dirname "$0")/../app" && ./start_grader.sh )

echo "== 2. REST Assured suite =="
( cd "$(dirname "$0")/../testing/rest-assured" && mvn -B test )

echo "== 3. Postman collection, headless =="
( cd "$(dirname "$0")/../testing/postman" && npx --yes newman run Sprints_Grader.postman_collection.json -e Sprints_Environments.postman_environment.json --reporters cli )

echo
echo "Log written to $OUT"
