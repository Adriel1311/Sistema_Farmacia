package com.medicalstore.pos.service;

import com.medicalstore.pos.repository.LoteRepository;
import com.medicalstore.pos.repository.MedicamentoRepository;
import com.medicalstore.pos.repository.OrdenCompraRepository;
import com.medicalstore.pos.repository.ProveedorRepository;
import com.medicalstore.pos.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdenCompraServiceTest {

    @Mock
    private OrdenCompraRepository ordenRepository;
    @Mock
    private ProveedorRepository proveedorRepository;
    @Mock
    private MedicamentoRepository medicamentoRepository;
    @Mock
    private LoteRepository loteRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private AuditoriaService auditoriaService;
    @Mock
    private ConfiguracionService configuracionService;

    private OrdenCompraService service;

    @BeforeEach
    void setUp() {
        service = new OrdenCompraService(
                ordenRepository, proveedorRepository, medicamentoRepository,
                loteRepository, usuarioRepository, auditoriaService, configuracionService);
    }

    @Test
    void getSugerencias_debeRespetarConfiguracionDesactivada() {
        when(configuracionService.getBoolean(
                ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO,
                ConfiguracionService.DEFAULT_ORDEN_SUGERIDA_AUTO))
                .thenReturn(false);

        assertThat(service.getSugerencias()).isEmpty();
        verifyNoInteractions(medicamentoRepository, loteRepository);
    }

    @Test
    void crearDesdeSugerencia_debeRechazarLaOperacionSiLaConfiguracionEstaDesactivada() {
        when(configuracionService.getBoolean(
                ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO,
                ConfiguracionService.DEFAULT_ORDEN_SUGERIDA_AUTO))
                .thenReturn(false);

        assertThatThrownBy(() -> service.crearDesdeSugerencia(List.of(), null, null, null))
                .hasMessageContaining("desactivada");

        verifyNoInteractions(ordenRepository, proveedorRepository, medicamentoRepository, auditoriaService);
    }
}
