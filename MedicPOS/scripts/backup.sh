#!/bin/bash
# ============================================
# FarmaMed - Backup Script
# Backup automatizado de base de datos PostgreSQL
# ============================================
set -euo pipefail

# Configuración
APP_NAME="farmamed"
BACKUP_DIR="/backups/${APP_NAME}"
RETENTION_DAYS=30
LOG_FILE="/var/log/${APP_NAME}/backup.log"
ENV_FILE="/opt/${APP_NAME}/.env.prod"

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

mkdir -p "${BACKUP_DIR}"
mkdir -p "$(dirname "${LOG_FILE}")"

log_info "=== INICIANDO BACKUP ==="

# Cargar variables de entorno
if [[ ! -f "/opt/farmamed/.env.prod" ]]; then
    log_error "Archivo /opt/farmamed/.env.prod no encontrado"
    exit 1
fi

source /opt/farmamed/.env.prod

# Validar variables requeridas
: "${DB_HOST:?DB_HOST no configurado}"
: "${DB_USER:?DB_USER no configurado}"
: "${DB_NAME:?DB_NAME no configurado}"
: "${DB_PASSWORD:?DB_PASSWORD no configurado}"

TIMESTAMP=$(date '+%Y%m%d_%H%M%S')
BACKUP_FILE="${BACKUP_DIR}/farmamed_${TIMESTAMP}.sql.gz"

log_info "Iniciando backup de ${DB_NAME}..."

# Ejecutar pg_dump desde contenedor postgres
if docker exec farmamed-postgres pg_dump -U "${DB_USER}" -d "${DB_NAME}" --no-owner --no-privileges | gzip > "${BACKUP_FILE}"; then
    SIZE=$(du -h "${BACKUP_FILE}" | cut -f1)
    log_info "Backup completado: ${BACKUP_FILE} (${SIZE})"
else
    log_error "Falló pg_dump"
    exit 1
fi

# Verificar integridad
if gzip -t "${BACKUP_FILE}"; then
    log_info "Verificación de integridad OK"
else
    log_error "Archivo corrupto"
    exit 1
fi

# Limpieza de backups antiguos
log_info "Limpiando backups > ${RETENTION_DAYS} días..."
DELETED=$(find "${BACKUP_DIR}" -name "farmamed_*.sql.gz" -mtime +${RETENTION_DAYS} -delete -print | wc -l)
log_info "Eliminados ${DELETED} backups antiguos"

# Actualizar symlink al último backup
ln -sf "${BACKUP_FILE}" "${BACKUP_DIR}/latest.sql.gz"
log_info "Symlink actualizado: ${BACKUP_DIR}/latest.sql.gz"

log_info "=== BACKUP COMPLETADO ==="