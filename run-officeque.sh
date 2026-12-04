#!/usr/bin/env sh

cd "$(dirname "$0")/backend" || exit 1

command -v java >/dev/null 2>&1 || {
    echo "Java 21 is required."
    exit 1
}

if [ -z "$DATABASE_URL" ]; then
    echo "Configure the database using README.md first."
    exit 1
fi

export OFFICEQUE_PROFILE=production
export PORT="${PORT:-8080}"

echo "OfficeQue - Production Mode"
echo "Open http://localhost:$PORT after startup."

exec ./mvnw spring-boot:run