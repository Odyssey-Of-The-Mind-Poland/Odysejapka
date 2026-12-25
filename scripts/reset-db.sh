#!/usr/bin/env bash
# Czyści LOKALNĄ bazę (DROP SCHEMA public) i wgrywa dane testowe z data/inserts.sql.
#
#   scripts/reset-db.sh       # pyta o potwierdzenie
#   scripts/reset-db.sh -y    # bez pytania
#
# Wymaga Dockera (baza z docker-compose.yml) i JDK 25 (schemat tworzy sam backend).
set -euo pipefail

cd "$(dirname "$0")/.."

DB_CONTAINER="${DB_CONTAINER:-odysejapka-postgres-1}"
DB_PORT="${DB_PORT:-24889}"
DATA_FILE="data/inserts.sql"
JAR="build/libs/Odysejapka-0.0.1-SNAPSHOT.jar"

sql() {
    docker exec -i "$DB_CONTAINER" psql -X -q -v ON_ERROR_STOP=1 -U odyseja -d odyseja "$@"
}

if [[ "${1:-}" != "-y" ]]; then
    read -r -p "Usunąć WSZYSTKIE dane z bazy w kontenerze $DB_CONTAINER? [t/N] " answer
    [[ "$answer" == "t" || "$answer" == "T" ]] || { echo "Przerwane."; exit 1; }
fi

sql -c "select 1" >/dev/null

export JAVA_HOME="${JAVA_HOME_25:-$(/usr/libexec/java_home -v 25)}"

echo "==> Buduję backend"
./gradlew bootJar -q

echo "==> Czyszczę bazę"
# Obrazki sponsorów to large objects, leżą poza schematem public.
sql >/dev/null <<'SQL'
SET lock_timeout = '10s';
SELECT lo_unlink(oid) FROM pg_largeobject_metadata;
DROP SCHEMA public CASCADE;
CREATE SCHEMA public;
SQL

echo "==> Tworzę schemat (jednorazowy start backendu)"
LOG="$(mktemp)"
APP_PID=""
cleanup() {
    [[ -n "$APP_PID" ]] && kill "$APP_PID" 2>/dev/null && wait "$APP_PID" 2>/dev/null
    rm -f "$LOG"
}
trap cleanup EXIT

GOOGLE_API_ENABLED=false SENTRY_DSN= DDL_AUTO=update \
    SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:$DB_PORT/odyseja" \
    "$JAVA_HOME/bin/java" -jar "$JAR" --server.port=0 >"$LOG" 2>&1 &
APP_PID=$!

for _ in $(seq 120); do
    grep -q "Started OdysejapkaApplication" "$LOG" && break
    kill -0 "$APP_PID" 2>/dev/null || break
    sleep 1
done
if ! grep -q "Started OdysejapkaApplication" "$LOG"; then
    echo "Backend nie wystartował:" >&2
    tail -n 40 "$LOG" >&2
    exit 1
fi
# Na pustej bazie część migracji loguje błędy "relation does not exist" - mają failOnError=false.
kill "$APP_PID" && wait "$APP_PID" 2>/dev/null || true
APP_PID=""

echo "==> Wgrywam dane z $DATA_FILE"
# data/inserts.sql jest starsze niż kolumna city.deleted, stąd wartość domyślna (taka jak w migracji 031).
sql -c "ALTER TABLE city ALTER COLUMN deleted SET DEFAULT false"
sql --single-transaction >/dev/null < "$DATA_FILE"

sql >/dev/null <<'SQL'
-- Miasto finałowe (level to ordinal enuma: FINAL = 0).
UPDATE city SET level = 0 WHERE name = 'finał';
UPDATE city SET level = 1 WHERE level IS NULL;
-- Sekwencje muszą zaczynać się za wgranymi id, inaczej pierwsze zapisy w apce kolidują.
SELECT setval('city_seq', (SELECT coalesce(max(id), 0) + 50 FROM city));
SELECT setval('info_seq', (SELECT coalesce(max(id), 0) + 50 FROM info));
SELECT setval('info_category_seq', (SELECT coalesce(max(id), 0) + 50 FROM info_category));
SELECT setval('performance_seq', (SELECT coalesce(max(id), 0) + 50 FROM performance));
SELECT setval('stage_seq', (SELECT coalesce(max(id), 0) + 50 FROM stage));
SQL

echo "==> Gotowe. Jeśli backend już działa (np. z IntelliJ), zrestartuj go."
