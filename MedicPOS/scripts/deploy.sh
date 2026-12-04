#!/bin/bash
# ============================================
# FarmaMed - Deploy Script
# Despliega la aplicación en producción
# ============================================
set -euo pipefail

# Configuración
APP_NAME="farmamed"
APP_DIR="/opt/${APP_NAME}"
COMPOSE_FILE="docker-compose.prod.yml"
ENV_FILE=".env.prod"
BACKUP_DIR="/backups/${APP_NAME}"
LOG_FILE="/var/log/${APP_NAME}/deploy.log"

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Funciones de logging
log_info() {
    echo -e "${GREEN}[INFO]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $(date '+%Y-%m-%d %H:%M:%S') $1" | tee -a "${LOG_FILE}"
}

# Verificar prerrequisitos
check_prerequisites() {
    log_info "Verificando prerrequisitos..."
    
    # Docker
    if ! command -v docker &> /dev/null; then
        log_error "Docker no está instalado"
        exit 1
    fi
    
    # Docker Compose
    if ! command -v docker-compose &> /dev/null; then
        log_error "Docker Compose no está instalado"
        exit 1
    fi
    
    # Archivo de entorno
    if [[ ! -f "${ENV_FILE}" ]]; then
        log_error "Archivo ${ENV_FILE} no encontrado"
        exit 1
    fi
    
    # Docker Compose file
    if [[ ! -f "${COMPOSE_FILE}" ]]; then
        log_error "Archivo ${COMPOSE_FILE} no encontrado"
        exit 1
    fi
    
    log_info "Prerrequisitos OK"
}

# Backup antes de deploy
backup_before_deploy() {
    log_info "Creando backup antes del deploy..."
    
    local timestamp=$(date '+%Y%m%d_%H%M%S')
    local backup_file="${BACKUP_DIR}/pre_deploy_${timestamp}.sql.gz"
    
    mkdir -p "${BACKUP_DIR}"
    
    # Obtener credenciales de BD del .env.prod
    source "${ENV_FILE}"
    
    if docker-compose -f "${COMPOSE_FILE}" exec -T postgres pg_dump -U "${DB_USER}" "${DB_NAME}" | gzip > "${backup_file}"; then
        log_info "Backup creado: ${backup_file}"
        echo "${backup_file}" > "${BACKUP_DIR}/latest_backup.txt"
    else
        log_warn "No se pudo crear backup de BD (¿contenedores no corriendo?)"
    fi
}

# Pull de imágenes
pull_images() {
    log_info "Descargando imágenes Docker..."
    docker-compose -f "${COMPOSE_FILE}" pull
    log_info "Imágenes actualizadas"
}

# Deploy con health checks
deploy() {
    log_info "Iniciando deploy..."
    
    # Levantar servicios
    docker-compose -f "${COMPOSE_FILE}" up -d --no-deps app
    
    # Health check con reintentos
    local max_attempts=30
    local attempt=1
    
    log_info "Esperando health check..."
    while [[ ${attempt} -le ${max_attempts} ]]; do
        if curl -sf http://localhost:8080/actuator/health/liveness > /dev/null 2>&1; then
            log_info "Health check OK (intento ${attempt}/${max_attempts})"
            return 0
        fi
        
        log_info "Esperando... (${attempt}/${max_attempts})"
        sleep 2
        ((attempt++))
    done
    
    log_error "Health check falló tras ${max_attempts} intentos"
    return 1
}

# Verificación post-deploy
post_deploy_checks() {
    log_info "Ejecutando verificaciones post-deploy..."
    
    # Verificar endpoints críticos
    local endpoints=(
        "/actuator/health/liveness"
        "/actuator/health/readiness"
        "/actuator/health"
        "/actuator/prometheus"
    )
    
    for endpoint in "${endpoints[@]}"; do
        if curl -sf "http://localhost:8080${endpoint}" > /dev/null; then
            log_info "✓ ${endpoint} OK"
        else
            log_error "✗ ${endpoint} FALLÓ"
            return 1
        fi
    done
    
    # Verificar métricas Prometheus
    if curl -sf http://localhost:8080/actuator/prometheus | grep -q "jvm_memory_used_bytes"; then
        log_info "✓ Métricas Prometheus OK"
    else
        log_error "✗ Métricas Prometheus FALLÓ"
        return 1
    fi
    
    log_info "Todas las verificaciones pasaron"
    return 0
}

# Rollback automático en caso de fallo
rollback() {
    log_warn "Iniciando rollback..."
    
    # Detener contenedor actual
    docker-compose -f "${COMPOSE_FILE}" stop app
    
    # Restaurar imagen anterior si existe
    if docker images --format "table {{.Repository}}:{{.Tag}}" | grep -q "${APP_NAME}-backend:previous"; then
        docker tag "${APP_NAME}-backend:previous" "${APP_NAME}-backend:current"
        log_info "Imagen anterior restaurada"
    fi
    
    # Levantar con imagen anterior
    docker-compose -f "${COMPOSE_FILE}" up -d --no-deps app
    
    # Verificar
    sleep 10
    if curl -sf http://localhost:8080/actuator/health/liveness > /dev/null; then
        log_info "Rollback exitoso"
    else
        log_error "Rollback falló"
        exit 1
    fi
}

# Limpieza de imágenes antiguas
cleanup() {
    log_info "Limpiando imágenes antiguas..."
    docker image prune -f --filter "until=72h" > /dev/null 2>&1 || true
    log_info "Limpieza completada"
}

# ============================================
# MAIN
# ============================================
main() {
    local start_time=$(date +%s)
    
    log_info "=== INICIANDO DEPLOY FARMAMED ==="
    log_info "Directorio: $(pwd)"
    log_info "Usuario: $(whoami)"
    
    # Crear directorio de logs
    mkdir -p "$(dirname "${LOG_FILE}")"
    
    # Verificar prerrequisitos
    check_prerequisites
    
    # Backup antes de deploy
    backup_before_deploy
    
    # Pull imágenes
    pull_images
    
    # Deploy
    if ! deploy; then
        log_error "Deploy falló, iniciando rollback..."
        rollback
        exit 1
    fi
    
    # Verificaciones post-deploy
    if ! post_deploy_checks; then
        log_error "Verificaciones post-deploy fallaron, iniciando rollback..."
        rollback
        exit 1
    fi
    
    # Limpieza
    cleanup
    
    local end_time=$(date +%s)
    local duration=$((end_time - start_time))
    
    log_info "=== DEPLOY COMPLETADO EN ${duration}s ==="
}

# Manejo de señales
trap 'log_error "Deploy interrumpido"; rollback; exit 1' INT TERM

# Ejecutar
main "$@"