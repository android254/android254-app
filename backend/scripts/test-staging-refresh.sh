#!/usr/bin/env bash
# Tests staging/refresh_sample_events.sql on the local stack and rolls everything back.
# `supabase test db` can't run it: its container sees only the tests folder, not the files this test loads.
set -euo pipefail

cd "$(dirname "$0")/../supabase"
container="supabase_db_$(sed -n 's/^project_id = "\(.*\)"/\1/p' config.toml | head -1)"

if ! docker inspect "$container" >/dev/null 2>&1; then
  echo "The local stack isn't running. Run \`supabase start\` in backend/ first." >&2
  exit 1
fi

folder="$(docker exec "$container" mktemp -d)"
trap 'docker exec "$container" rm -rf "$folder"' EXIT
docker exec "$container" mkdir "$folder/staging"
docker exec -i "$container" sh -c "cat > $folder/seed.sql" < seed.sql
for file in staging/*.sql; do
  docker exec -i "$container" sh -c "cat > $folder/$file" < "$file"
done

output="$(docker exec "$container" psql -XqAt -U postgres -d postgres -v ON_ERROR_STOP=1 \
  -c 'set search_path = public, extensions' -f "$folder/staging/refresh_sample_events_test.sql")"
echo "$output"

planned="$(sed -n 's/^1\.\.\([0-9]*\)$/\1/p' <<<"$output")"
passed="$(grep -c '^ok ' <<<"$output" || true)"
if [[ -z "$planned" || "$passed" != "$planned" ]]; then
  echo "Failed: $passed of ${planned:-?} checks passed." >&2
  exit 1
fi
