package com.medicalstore.pos.config;

import com.medicalstore.pos.service.AlertaService;
import com.medicalstore.pos.service.AuditoriaService;
import com.medicalstore.pos.service.ConfiguracionService;
import com.medicalstore.pos.service.LoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MaintenanceSchedulerTest {

    @Mock
    private AlertaService alertaService;

    @Mock
    private AlertScheduler alertScheduler;

    @Mock
    private LoteService loteService;

    @Mock
    private AuditoriaService auditoriaService;

    @Mock
    private ConfiguracionService configuracionService;

    private MaintenanceScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new MaintenanceScheduler(
                alertaService, alertScheduler, loteService, auditoriaService, configuracionService);
    }

    @Test
    void generarAlertasDiarias_delegaEnAlertScheduler() {
        scheduler.generarAlertasDiarias();

        verify(alertScheduler).evaluarAlertasDiarias();
    }

    @Test
    void halfHourlyAlertasCheck_delegaEnAlertScheduler() {
        scheduler.halfHourlyAlertasCheck();

        verify(alertScheduler).evaluarAlertasPostOperacion();
    }
}
