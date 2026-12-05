package com.medicalstore.pos.config;

import com.medicalstore.pos.service.AlertaService;
import com.medicalstore.pos.service.ConfiguracionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
@EnableScheduling
public class AlertScheduler {

    private static final ZoneId FARMAMED_ZONE = ZoneId.of("America/Lima");
    private static final Logger log = LoggerFactory.getLogger(AlertScheduler.class);

    private final AlertaService alertaService;
    private final ConfiguracionService configuracionService;
    private LocalDate ultimaEvaluacionDiaria;

    public AlertScheduler(AlertaService alertaService, ConfiguracionService configuracionService) {
        this.alertaService = alertaService;
        this.configuracionService = configuracionService;
    }

    /**
     * Comprueba cada minuto si llegó la hora diaria configurada para revisar alertas.
     */
    @Scheduled(cron = "0 * * * * *", zone = "America/Lima")
    public synchronized void comprobarHoraEvaluacionDiaria() {
        evaluarAlertasEn(LocalDateTime.now(FARMAMED_ZONE));
    }

    synchronized void evaluarAlertasEn(LocalDateTime ahora) {
        String horaConfigurada = configuracionService.getString(
                ConfiguracionService.CLAVE_HORA_EVALUACION,
                ConfiguracionService.DEFAULT_HORA_EVALUACION_ALERTAS);
        LocalTime horaEvaluacion;
        try {
            horaEvaluacion = LocalTime.parse(horaConfigurada);
        } catch (DateTimeException e) {
            log.error("Hora de evaluación de alertas inválida en configuración: {}", horaConfigurada, e);
            return;
        }

        LocalDateTime minutoActual = ahora.truncatedTo(ChronoUnit.MINUTES);
        LocalDate fechaActual = minutoActual.toLocalDate();
        if (!minutoActual.toLocalTime().equals(horaEvaluacion)
                || fechaActual.equals(ultimaEvaluacionDiaria)) {
            return;
        }

        if (evaluarAlertasDiariasInterno()) {
            ultimaEvaluacionDiaria = fechaActual;
        }
    }

    public void evaluarAlertasDiarias() {
        evaluarAlertasDiariasInterno();
    }

    private boolean evaluarAlertasDiariasInterno() {
        try {
            var alertas = alertaService.getAll();
            long altaPrioridad = alertas.stream()
                    .filter(a -> a.getPrioridad() == com.medicalstore.pos.dto.response.AlertaResponse.Prioridad.ALTA)
                    .filter(a -> !Boolean.TRUE.equals(a.getAtendida()))
                    .count();

            if (altaPrioridad > 0) {
                log.info("Evaluación diaria - {} alertas de alta prioridad pendientes", altaPrioridad);
            } else {
                log.info("Evaluación diaria - Sin alertas críticas pendientes");
            }
            return true;
        } catch (Exception e) {
            log.error("Error en evaluación diaria de alertas", e);
            return false;
        }
    }

    /**
     * RN05.2: También se revisan después de cada venta o ingreso.
     * Este método puede ser llamado programáticamente desde los services.
     */
    public void evaluarAlertasPostOperacion() {
        try {
            var alertas = alertaService.getAll();
            long altaPrioridad = alertas.stream()
                    .filter(a -> a.getPrioridad() == com.medicalstore.pos.dto.response.AlertaResponse.Prioridad.ALTA)
                    .filter(a -> !Boolean.TRUE.equals(a.getAtendida()))
                    .count();

            if (altaPrioridad > 0) {
                log.info("Evaluación post-operación - {} alertas de alta prioridad pendientes", altaPrioridad);
            }
        } catch (Exception e) {
            log.error("Error en evaluación post-operación de alertas", e);
        }
    }
}