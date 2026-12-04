package com.medicalstore.pos.service;

import com.medicalstore.pos.entity.Lote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class DispensacionServiceTest {

    private DispensacionService dispensacionService;

    @BeforeEach
    void setUp() {
        dispensacionService = new DispensacionService(
                null, null, null, null, null, null, null, null, null, null);
    }

    @Test
    void loteQueVenceEn21DiasNoEstaDentroDelPlazoDeDispensacion() {
        LocalDate hoy = LocalDate.now();
        Lote lote = loteQueVenceEn(hoy, 21);

        assertThat(dispensacionService.estaDentroDelPlazoDeDispensacion(lote, hoy)).isFalse();
    }

    @Test
    void loteQueVenceEn22DiasEstaDentroDelPlazoDeDispensacion() {
        LocalDate hoy = LocalDate.now();
        Lote lote = loteQueVenceEn(hoy, 22);

        assertThat(dispensacionService.estaDentroDelPlazoDeDispensacion(lote, hoy)).isTrue();
    }

    @Test
    void loteVencidoNoEstaDisponibleParaDispensar() {
        LocalDate hoy = LocalDate.now();
        Lote lote = loteQueVenceEn(hoy, -1);

        assertThat(dispensacionService.esLoteDisponibleParaDispensar(lote, hoy)).isFalse();
    }

    @Test
    void loteSinStockNoEstaDisponibleParaDispensar() {
        LocalDate hoy = LocalDate.now();
        Lote lote = loteQueVenceEn(hoy, 30);
        lote.setCantidadActual(0);

        assertThat(dispensacionService.esLoteDisponibleParaDispensar(lote, hoy)).isFalse();
    }

    private Lote loteQueVenceEn(LocalDate hoy, long dias) {
        return Lote.builder()
                .fechaVencimiento(hoy.plusDays(dias))
                .cantidadActual(1)
                .build();
    }
}
