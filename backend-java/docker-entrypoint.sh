#!/bin/sh
# Auto-initializes the local SQLite database from the schema file if it
# doesn't already exist. This means nobody running this project needs to
# install SQLite, MySQL, or any database software themselves -- the
# container handles it on first start.

DB_FILE="/app/data/local_node.db"
SCHEMA_FILE="/app/database/02_schema_sqlite.sql"

mkdir -p /app/data

if [ ! -f "$DB_FILE" ]; then
  echo "No local database found -- initializing from schema..."
  sqlite3 "$DB_FILE" < "$SCHEMA_FILE"

  # Set a real bcrypt hash for the demo user (password: demo123) so login
  # works out of the box, replacing the placeholder in the seed file.
  DEMO_HASH='$2b$10$f5YUMMpQk6HOpTZa3e6QROzSgw.aEbBy1zTQ.FPLmdwO3MVhHhxcC'
  sqlite3 "$DB_FILE" "UPDATE users SET password_hash='$DEMO_HASH' WHERE uid='ASHA001';"
  echo "Database initialized. Demo login: ASHA001 / demo123"
else
  echo "Existing local database found -- skipping initialization."
fi

exec java -jar app.jar
