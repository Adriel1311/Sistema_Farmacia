package com.medicalstore.pos.service;

import com.medicalstore.pos.config.AlertScheduler;
import com.medicalstore.pos.dto.request.RegistrarLoteRequest;
import com.medicalstore.pos.entity.Medicamento;
import com.medicalstore.pos.exception.BusinessRuleException;
import com.medicalstore.pos.exception.ConflictException;
import com.medicalstore.pos.repository.LoteRepository;
import com.medicalstore.pos.repository.MedicamentoRepository;
import com.medicalstore.pos.repository.MovimientoInventarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Year;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoteServiceTest {

    @Mock
    private LoteRepository loteRepository;
    @Mock
    private MedicamentoRepository medicamentoRepository;
    @Mock
    private MovimientoInventarioRepository movimientoRepository;
    @Mock
    private ConfiguracionService configuracionService;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private AlertScheduler alertScheduler;

    private LoteService loteService;

    @BeforeEach
    void setUp() {
        loteService = new LoteService(
                loteRepository,
                medicamentoRepository,
                movimientoRepository,
                configuracionService,
                auditoriaService,
                alertScheduler);
    }

    @Test
    void generarNumeroLoteSugerido_incrementaSecuenciaDelMedicamentoYAnio() {
        Medicamento medicamento = Medicamento.builder()
                .id(7L)
                .codigo("MED-007")
                .build();
        when(medicamentoRepository.findById(7L)).thenReturn(Optional.of(medicamento));
        String prefijo = "MED-007-" + Year.now().getValue() + "-";
        when(loteRepository.findMaxSecuenciaByMedicamentoAndYear(7L, prefijo)).thenReturn(12);

        String numero = loteService.generarNumeroLoteSugerido(7L);

        assertEquals(prefijo + "013", numero);
    }

    @Test
    void registrarIngreso_rechazaNumeroRepetidoGlobalmente() {
        Medicamento medicamento = Medicamento.builder()
                .id(2L)
                .codigo("MED-002")
                .nombre("Medicamento de prueba")
                .activo(true)
                .build();
        when(medicamentoRepository.findByIdWithProveedor(2L)).thenReturn(Optional.of(medicamento));
        String numeroDuplicado = "MED-002-" + Year.now().getValue() + "-001";
        when(loteRepository.existsNumeroLoteNormalizado(numeroDuplicado)).thenReturn(true);

        RegistrarLoteRequest request = new RegistrarLoteRequest();
        request.setMedicamentoId(2L);
        request.setNumeroLote("  " + numeroDuplicado + "  ");

        assertThrows(ConflictException.class, () -> loteService.registrarIngreso(request, null, null));
        verify(loteRepository).existsNumeroLoteNormalizado(numeroDuplicado);
    }

    @Test
    void registrarIngreso_rechazaNumeroGeneradoParaOtroMedicamento() {
        Medicamento medicamento = Medicamento.builder()
                .id(2L)
                .codigo("MED-002")
                .nombre("Medicamento de prueba")
                .activo(true)
                .build();
        when(medicamentoRepository.findByIdWithProveedor(2L)).thenReturn(Optional.of(medicamento));
        String numeroDeOtroMedicamento = "MED-001-" + Year.now().getValue() + "-001";
        when(loteRepository.existsNumeroLoteNormalizado(numeroDeOtroMedicamento)).thenReturn(false);
        when(loteRepository.findMaxSecuenciaByMedicamentoAndYear(
                2L, "MED-002-" + Year.now().getValue() + "-")).thenReturn(0);

        RegistrarLoteRequest request = new RegistrarLoteRequest();
        request.setMedicamentoId(2L);
        request.setNumeroLote(numeroDeOtroMedicamento);

        assertThrows(BusinessRuleException.class, () -> loteService.registrarIngreso(request, null, null));
    }
}
