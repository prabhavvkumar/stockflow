#!/bin/bash
# Adds example data. Start the backend once first, because it creates the admin account.
# Usage: ./database/load-sample-data.sh        (add -p if your MySQL root user has a password)
set -euo pipefail
cd "$(dirname "$0")"

run() { mysql -h 127.0.0.1 -u root "$@" stockflow_db; }

ready=$(echo "SELECT (SELECT COUNT(*) FROM users WHERE role = 'ADMIN') > 0
  AND (SELECT COUNT(*) FROM products) = 0 AND (SELECT COUNT(*) FROM suppliers) = 0" | run "$@" -N)
if [ "$ready" != 1 ]; then
  echo "Nothing was added. Sample data needs an admin account, and no products or suppliers yet."
  exit 1
fi

run "$@" < sample-data.sql
echo "Sample data is ready."
