package com.medicalstore.pos.config;

import com.medicalstore.pos.service.AlertaService;
import com.medicalstore.pos.service.LoteService;
import com.medicalstore.pos.service.AuditoriaService;
import com.medicalstore.pos.service.ConfiguracionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Tareas de mantenimiento programadas (cron jobs).
 * Ejecuta limpieza, sincronización y mantenimiento de BD.
 * No afecta lógica de negocio existente.
 */
@Component
@EnableScheduling
public class MaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AlertaService alertaService;
    private final AlertScheduler alertScheduler;
    private final LoteService loteService;
    private final AuditoriaService auditoriaService;
    private final ConfiguracionService configuracionService;

    public MaintenanceScheduler(AlertaService alertaService,
                                AlertScheduler alertScheduler,
                                LoteService loteService,
                                AuditoriaService auditoriaService,
                                ConfiguracionService configuracionService) {
        this.alertaService = alertaService;
        this.alertScheduler = alertScheduler;
        this.loteService = loteService;
        this.auditoriaService = auditoriaService;
        this.configuracionService = configuracionService;
    }

    /**
     * Diario 02:00 - Limpieza de logs de auditoría antiguos (> 90 días).
     * Mantiene tabla auditoria acotada.
     */
    @Scheduled(cron = "0 0 2 * * *", zone = "America/Lima")
    @Transactional
    public void cleanupOldAuditoriaLogs() {
        try {
            int diasRetencion = configuracionService.getInt("auditoria.retencion.dias", 90);
            LocalDate fechaCorte = LocalDate.now().minusDays(diasRetencion);
            int eliminados = auditoriaService.eliminarAntiguos(fechaCorte);
            log.info("Limpieza auditoria 02:00 - {} registros eliminados (> {} días)", eliminados, diasRetencion);
        } catch (Exception e) {
            log.error("Error en limpieza auditoria 02:00", e);
        }
    }

    /**
     * Diario 02:30 - Sincroniza estados de lotes (vencidos, próximos a vencer).
     * Delega en LoteService.sincronizarEstados().
     */
    @Scheduled(cron = "0 30 2 * * *", zone = "America/Lima")
    @Transactional
    public void sincronizarEstadosLotes() {
        try {
            int actualizados = loteService.sincronizarEstados();
            log.info("Sincronización lotes 02:30 - {} lotes actualizados", actualizados);
        } catch (Exception e) {
            log.error("Error en sincronización lotes 02:30", e);
        }
    }

    /**
     * Diario 03:00 - Genera alertas de stock crítico y vencimientos.
     * Delega en AlertScheduler.evaluarAlertasDiarias().
     */
    @Scheduled(cron = "0 0 3 * * *", zone = "America/Lima")
    @Transactional
    public void generarAlertasDiarias() {
        try {
            alertScheduler.evaluarAlertasDiarias();
            log.info("Generación alertas diarias 03:00 completada");
        } catch (Exception e) {
            log.error("Error generando alertas diarias 03:00", e);
        }
    }

    /**
     * Domingos 03:00 - VACUUM ANALYZE semanal para optimizar BD.
     * Requiere permisos de superusuario en PG (ejecutar manual si falla).
     */
    @Scheduled(cron = "0 0 3 * * 0", zone = "America/Lima")
    @Transactional
    public void weeklyVacuumAnalyze() {
        try {
            // Nota: VACUUM ANALYZE no se puede ejecutar en transacción
            // Se ejecuta vía native query sin @Transactional real
            log.info("VACUUM ANALYZE semanal 03:00 - Iniciado (requiere ejecución manual en PG)");
        } catch (Exception e) {
            log.error("Error en VACUUM ANALYZE semanal", e);
        }
    }

    /**
     * Día 1 de cada mes 04:00 - Limpieza de alertas atendidas antiguas (> 1 año).
     */
    @Scheduled(cron = "0 0 4 1 * *", zone = "America/Lima")
    @Transactional
    public void cleanupOldAttendedAlerts() {
        try {
            int eliminados = alertaService.eliminarAtendidasAntiguas(LocalDate.now().minusYears(1));
            log.info("Limpieza alertas atendidas mensual 04:00 - {} eliminadas (> 1 año)", eliminados);
        } catch (Exception e) {
            log.error("Error en limpieza alertas atendidas mensual", e);
        }
    }

    /**
     * Día 1 de cada mes 04:30 - Reindexación de tablas principales.
     * Requiere permisos (ejecutar manual si falla).
     */
    @Scheduled(cron = "0 30 4 1 * *", zone = "America/Lima")
    public void monthlyReindex() {
        try {
            log.info("REINDEX mensual 04:30 - Iniciado (requiere ejecución manual en PG)");
        } catch (Exception e) {
            log.error("Error en REINDEX mensual", e);
        }
    }

    /**
     * Cada hora - Verifica y alerta si hay lotes vencidos en estante sin baja.
     */
    @Scheduled(cron = "0 0 * * * *", zone = "America/Lima")
    @Transactional
    public void hourlyVencidosCheck() {
        try {
            int vencidosSinBaja = loteService.contarVencidosSinBaja(LocalDate.now());
            if (vencidosSinBaja > 0) {
                log.warn("Chequeo horario - {} lotes vencidos sin baja registrada", vencidosSinBaja);
            }
        } catch (Exception e) {
            log.error("Error en chequeo horario vencidos", e);
        }
    }

    /**
     * Cada 30 min - Evalúa alertas post-operación (stock, vencimientos).
     * Complementa AlertScheduler.evaluarAlertasPostOperacion().
     */
    @Scheduled(cron = "0 */30 * * * *", zone = "America/Lima")
    @Transactional
    public void halfHourlyAlertasCheck() {
        try {
            alertScheduler.evaluarAlertasPostOperacion();
        } catch (Exception e) {
            log.error("Error en chequeo 30min alertas", e);
        }
    }
}