package com.medicalstore.pos.config;

import com.medicalstore.pos.service.AlertaService;
import com.medicalstore.pos.service.ConfiguracionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertSchedulerTest {

    @Mock
    private AlertaService alertaService;
    @Mock
    private ConfiguracionService configuracionService;

    private AlertScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new AlertScheduler(alertaService, configuracionService);
    }

    private void configurarHoraDefault() {
        when(configuracionService.getString(
                ConfiguracionService.CLAVE_HORA_EVALUACION,
                ConfiguracionService.DEFAULT_HORA_EVALUACION_ALERTAS))
                .thenReturn(ConfiguracionService.DEFAULT_HORA_EVALUACION_ALERTAS);
    }

    @Test
    void evaluarAlertasDiarias_debeLlamarAlertaServiceYLogear() {
        when(alertaService.getAll()).thenReturn(java.util.Collections.emptyList());

        scheduler.evaluarAlertasDiarias();

        verify(alertaService).getAll();
    }

    @Test
    void evaluarAlertasPostOperacion_debeLlamarAlertaServiceYLogear() {
        when(alertaService.getAll()).thenReturn(java.util.Collections.emptyList());

        scheduler.evaluarAlertasPostOperacion();

        verify(alertaService).getAll();
    }

    @Test
    void evaluarAlertasDiarias_debeManejarExcepcionGracefully() {
        when(alertaService.getAll()).thenThrow(new RuntimeException("DB Error"));

        scheduler.evaluarAlertasDiarias();

        verify(alertaService).getAll();
    }

    @Test
    void evaluarAlertasEn_debeUsarLaHoraConfiguradaUnaVezPorDia() {
        configurarHoraDefault();
        when(alertaService.getAll()).thenReturn(java.util.Collections.emptyList());
        LocalDateTime horaConfigurada = LocalDateTime.of(2026, 12, 5, 7, 0);

        scheduler.evaluarAlertasEn(horaConfigurada);
        scheduler.evaluarAlertasEn(horaConfigurada.plusSeconds(30));

        verify(alertaService, times(1)).getAll();
    }

    @Test
    void evaluarAlertasEn_noDebeEvaluarFueraDeLaHoraConfigurada() {
        configurarHoraDefault();
        scheduler.evaluarAlertasEn(LocalDateTime.of(2026, 12, 5, 7, 1));

        verifyNoInteractions(alertaService);
    }

    @Test
    void evaluarAlertasEn_debeRespetarUnaHoraPersonalizada() {
        when(configuracionService.getString(
                ConfiguracionService.CLAVE_HORA_EVALUACION,
                ConfiguracionService.DEFAULT_HORA_EVALUACION_ALERTAS))
                .thenReturn("09:15");
        when(alertaService.getAll()).thenReturn(java.util.Collections.emptyList());

        scheduler.evaluarAlertasEn(LocalDateTime.of(2026, 12, 5, 9, 15));

        verify(alertaService).getAll();
    }

    @Test
    void evaluarAlertasEn_reintentaEseDiaSiLaEvaluacionFalla() {
        configurarHoraDefault();
        when(alertaService.getAll())
                .thenThrow(new RuntimeException("DB Error"))
                .thenReturn(java.util.Collections.emptyList());
        LocalDateTime horaConfigurada = LocalDateTime.of(2026, 12, 5, 7, 0);

        scheduler.evaluarAlertasEn(horaConfigurada);
        scheduler.evaluarAlertasEn(horaConfigurada.plusSeconds(30));

        verify(alertaService, times(2)).getAll();
    }
}