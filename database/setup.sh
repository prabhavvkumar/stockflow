#!/bin/bash
# Creates the main database, the test database, their tables and one restricted MySQL user.
# Safe to run again: it never drops anything.
# Usage: ./database/setup.sh        (add -p if your MySQL root user has a password)
set -euo pipefail
cd "$(dirname "$0")/.."

set -a
source .env
set +a

mysql -h 127.0.0.1 -u root "$@" <<SQL
CREATE DATABASE IF NOT EXISTS stockflow_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS stockflow_test CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'stockflow_app'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
ALTER USER 'stockflow_app'@'localhost' IDENTIFIED BY '${DB_PASSWORD}';
GRANT SELECT, INSERT, UPDATE, DELETE ON stockflow_db.* TO 'stockflow_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON stockflow_test.* TO 'stockflow_app'@'localhost';
SQL

mysql -h 127.0.0.1 -u root "$@" stockflow_db < database/schema.sql
mysql -h 127.0.0.1 -u root "$@" stockflow_test < database/schema.sql

echo "Databases are ready."
