#!/usr/bin/env bash
# Measures both applications on this machine (~2.5 minutes). Build them first: scripts/build.sh
set -euo pipefail
cd "$(dirname "$0")/.."
db=$(docker run -d --rm -e POSTGRES_USER=billing -e POSTGRES_PASSWORD=billing -e POSTGRES_DB=billing -p 127.0.0.1::5432 \
    -v "$PWD/db/schema.sql:/docker-entrypoint-initdb.d/1.sql:ro" \
    -v "$PWD/db/data.sql:/docker-entrypoint-initdb.d/2.sql:ro" postgres:19-alpine)
trap 'docker stop "$db" > /dev/null' EXIT
until docker exec "$db" psql -h localhost -U billing -c 'select count(*) from payment' > /dev/null 2>&1; do sleep 0.5; done
export DB_URL="jdbc:postgresql://$(docker port "$db" 5432/tcp)/billing"
java bench/Bench.java
