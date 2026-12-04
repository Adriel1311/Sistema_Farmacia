#!/bin/bash
# ============================================
# FarmaMed - Database Initialization Script
# Se ejecuta al crear el contenedor PostgreSQL por primera vez
# ============================================
set -euo pipefail

echo "=== Inicializando base de datos FarmaMed ==="

# Esperar a que PostgreSQL esté listo
until pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"; do
    echo "Esperando a PostgreSQL..."
    sleep 2
done

# Crear esquema farmamed si no existe
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" <<-EOSQL
    -- Crear esquema farmamed
    CREATE SCHEMA IF NOT EXISTS farmamed AUTHORIZATION $POSTGRES_USER;
    
    -- Otorgar permisos
    GRANT ALL ON SCHEMA farmamed TO $POSTGRES_USER;
    GRANT ALL ON ALL TABLES IN SCHEMA farmamed TO $POSTGRES_USER;
    GRANT ALL ON ALL SEQUENCES IN SCHEMA farmamed TO $POSTGRES_USER;
    GRANT ALL ON ALL FUNCTIONS IN SCHEMA farmamed TO $POSTGRES_USER;
    
    -- Configurar search_path por defecto
    ALTER DATABASE $POSTGRES_DB SET search_path = farmamed, public;
    
    -- Extensiones útiles
    CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
    CREATE EXTENSION IF NOT EXISTS "pgcrypto";
    CREATE EXTENSION IF NOT EXISTS "pg_trgm";
    
    -- Configuración de performance
    ALTER SYSTEM SET shared_buffers = '512MB';
    ALTER SYSTEM SET effective_cache_size = '1GB';
    ALTER SYSTEM SET maintenance_work_mem = '128MB';
    ALTER SYSTEM SET checkpoint_completion_target = 0.9;
    ALTER SYSTEM SET wal_buffers = '16MB';
    ALTER SYSTEM SET default_statistics_target = 100;
    ALTER SYSTEM SET random_page_cost = 1.1;
    ALTER SYSTEM SET effective_io_concurrency = 200;
    
    SELECT pg_reload_conf();
EOSQL

echo "=== Base de datos inicializada correctamente ==="