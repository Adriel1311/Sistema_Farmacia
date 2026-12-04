#!/bin/bash
# ============================================
# FarmaMed - Rollback Script
# Rollback rápido a versión anterior
# ============================================
set -euo pipefail

APP_NAME="farmamed"
COMPOSE_FILE="docker-compose.prod.yml"
LOG_FILE="/var/log/${APP_NAME}/rollback.log"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log_info() {
    echo -e "${GREEN}[INFO]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

mkdir -p "$(dirname "${LOG_FILE}")"

log_info "=== INICIANDO ROLLBACK ==="

# Verificar que existe imagen anterior
if ! docker images --format "table {{.Repository}}:{{.Tag}}" | grep -q "farmamed-backend:previous"; then
    log_error "No existe imagen 'farmamed-backend:previous' para rollback"
    exit 1
fi

log_info "Deteniendo contenedor actual..."
docker-compose -f docker-compose.prod.yml stop app

log_info "Restaurando imagen anterior..."
docker tag farmamed-backend:previous farmamed-backend:current

log_info "Levantando con imagen anterior..."
docker-compose -f docker-compose.prod.yml up -d --no-deps app

log_info "Esperando health check..."
for i in {1..30}; do
    if curl -sf http://localhost:8080/actuator/health/liveness > /dev/null 2>&1; then
        log_info "Rollback exitoso - Health check OK"
        exit 0
    fi
    sleep 2
done

log_error "Rollback falló - Health check falló tras 30 intentos"
exit 1