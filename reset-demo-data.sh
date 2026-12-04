#!/usr/bin/env sh
# Delete the local database and uploads; demo data is re-created on the next start. Stop OfficeQue first.
cd "$(dirname "$0")/backend" || exit 1
printf "Type YES to delete backend/data and restore demo data: "; read ok
[ "$ok" = "YES" ] && rm -rf data && echo "Done. Start OfficeQue again." || echo "Cancelled."
