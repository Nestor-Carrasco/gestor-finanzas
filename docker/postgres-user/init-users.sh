#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
    CREATE USER gestorfinanzas_migration WITH PASSWORD '$POSTGRES_MIGRATION_PASSWORD';
    GRANT ALL PRIVILEGES ON DATABASE $POSTGRES_DB TO gestorfinanzas_migration;
    GRANT ALL ON SCHEMA public TO gestorfinanzas_migration;

    CREATE USER gestorfinanzas_app WITH PASSWORD '$POSTGRES_APP_PASSWORD';
    GRANT CONNECT ON DATABASE $POSTGRES_DB TO gestorfinanzas_app;
    GRANT USAGE ON SCHEMA public TO gestorfinanzas_app;
EOSQL
