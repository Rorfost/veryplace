#!/bin/bash
# Puts a copy of the database into a NEW and empty database. See "Bring the Data Back" in docs/OPERATIONS.md.
#
# usage: bash backup/restore.sh <veryplace.dump.age> <file with the secret key> <address of the empty database>
#
# Needs Docker. It starts "age" and the PostgreSQL tools in containers, so you install nothing.
set -euo pipefail

if [ $# -ne 3 ]; then
    grep '^# usage' "$0" | cut -c3-
    exit 1
fi

copy=$1
database=$3

# Goes into the container as a variable, because Docker on Windows does not find every path.
SECRET_KEY=$(cat "$2")
export SECRET_KEY

ask() {
    docker run --rm --network host postgres:18-alpine psql "$database" --quiet --no-align --tuples-only --command "$1"
}

if [ "$(ask "SELECT count(*) FROM pg_tables WHERE schemaname = 'public'")" != "0" ]; then
    echo "This database is not empty. Create a new one, so nothing can be lost."
    exit 1
fi

docker run --rm --interactive --env SECRET_KEY alpine:3.23 \
    sh -c 'apk add --quiet age && echo "$SECRET_KEY" > key && age --decrypt --identity key' < "$copy" \
    | docker run --rm --interactive --network host postgres:18-alpine \
        pg_restore --dbname "$database" --no-owner --no-privileges --exit-on-error --single-transaction

# The copy has no content of secrets. Without this, their links would only show an error.
ask "DELETE FROM shared_items WHERE kind = 'SECRET'"

echo "Done. Accounts in the new database: $(ask "SELECT count(*) FROM accounts")"
