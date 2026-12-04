#!/bin/bash
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<-EOSQL
  CREATE ROLE byt_app LOGIN PASSWORD '${BYT_DB_PASSWORD}';
  CREATE ROLE ops_readonly LOGIN PASSWORD '${OPS_READONLY_PASSWORD}';
  ALTER ROLE ops_readonly SET default_transaction_read_only = on;
  ALTER ROLE ops_readonly SET statement_timeout = '10s';
  ALTER ROLE ops_readonly SET search_path = rpt;
  CREATE DATABASE byt OWNER byt_app;
  REVOKE ALL ON DATABASE byt FROM PUBLIC;
  GRANT CONNECT ON DATABASE byt TO ops_readonly;
EOSQL
