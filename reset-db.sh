#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

# Close the application before resetting its SQLite database.
rm -f -- data/clinic.db data/clinic.db-wal data/clinic.db-shm data/clinic.db-journal
echo "Database reset. Start the app again and import availability with option 1."
