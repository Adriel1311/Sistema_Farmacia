package com.medicalstore.pos.service;

import com.medicalstore.pos.dto.request.UpdateConfiguracionRequest;
import com.medicalstore.pos.entity.ConfiguracionSistema;
import com.medicalstore.pos.repository.ConfiguracionSistemaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfiguracionServiceTest {

    @Mock
    private ConfiguracionSistemaRepository configuracionRepository;
    @Mock
    private com.medicalstore.pos.service.AuditoriaService auditoriaService;

    private ConfiguracionService configuracionService;

    @BeforeEach
    void setUp() {
        configuracionService = new ConfiguracionService(configuracionRepository, auditoriaService);
    }

    @Test
    void getInt_debeRetornarValorParseadoCuandoExiste() {
        // Given
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave("test.clave")
                .valor("42")
                .build();
        when(configuracionRepository.findByClave("test.clave")).thenReturn(Optional.of(config));

        // When
        int result = configuracionService.getInt("test.clave", 0);

        // Then
        assertThat(result).isEqualTo(42);
    }

    @Test
    void getInt_debeRetornarDefaultCuandoNoExiste() {
        // Given
        when(configuracionRepository.findByClave("inexistente")).thenReturn(Optional.empty());

        // When
        int result = configuracionService.getInt("inexistente", 100);

        // Then
        assertThat(result).isEqualTo(100);
    }

    @Test
    void getInt_debeRetornarDefaultCuandoValorNoEsNumerico() {
        // Given
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave("test.clave")
                .valor("no-numerico")
                .build();
        when(configuracionRepository.findByClave("test.clave")).thenReturn(Optional.of(config));

        // When
        int result = configuracionService.getInt("test.clave", 99);

        // Then
        assertThat(result).isEqualTo(99);
    }

    @Test
    void getBoolean_debeRetornarTrueCuandoValorEsTrue() {
        // Given
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave("test.bool")
                .valor("true")
                .build();
        when(configuracionRepository.findByClave("test.bool")).thenReturn(Optional.of(config));

        // When
        boolean result = configuracionService.getBoolean("test.bool", false);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void getBoolean_debeRetornarFalseCuandoValorEsFalse() {
        // Given
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave("test.bool")
                .valor("false")
                .build();
        when(configuracionRepository.findByClave("test.bool")).thenReturn(Optional.of(config));

        // When
        boolean result = configuracionService.getBoolean("test.bool", true);

        // Then
        assertThat(result).isFalse();
    }

    @Test
    void getBoolean_debeRetornarDefaultCuandoNoExiste() {
        // Given
        when(configuracionRepository.findByClave("inexistente")).thenReturn(Optional.empty());

        // When
        boolean result = configuracionService.getBoolean("inexistente", true);

        // Then
        assertThat(result).isTrue();
    }

    @Test
    void getDiasCritico_debeUsarCacheEnSegundaLlamada() {
        // Given
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave(ConfiguracionService.CLAVE_DIAS_CRITICO)
                .valor("25")
                .build();
        when(configuracionRepository.findByClave(ConfiguracionService.CLAVE_DIAS_CRITICO)).thenReturn(Optional.of(config));

        // When - primera llamada (va a BD)
        int result1 = configuracionService.getDiasCritico();
        // Segunda llamada (debe usar cache)
        int result2 = configuracionService.getDiasCritico();

        // Then
        assertThat(result1).isEqualTo(25);
        assertThat(result2).isEqualTo(25);
        // Verificar que solo se llamó una vez al repositorio
        verify(configuracionRepository, times(1)).findByClave(ConfiguracionService.CLAVE_DIAS_CRITICO);
    }

    @Test
    void getDiasProximo_debeRetornarDefaultCuandoNoConfigurado() {
        // Given
        when(configuracionRepository.findByClave(ConfiguracionService.CLAVE_DIAS_PROXIMO)).thenReturn(Optional.empty());

        // When
        int result = configuracionService.getDiasProximo();

        // Then
        assertThat(result).isEqualTo(ConfiguracionService.DEFAULT_DIAS_PROXIMO);
    }

    @Test
    void getString_debeRetornarValorConfiguradoYDefaultCuandoFalta() {
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave(ConfiguracionService.CLAVE_HORA_EVALUACION)
                .valor("08:30")
                .build();
        when(configuracionRepository.findByClave(ConfiguracionService.CLAVE_HORA_EVALUACION))
                .thenReturn(Optional.of(config));
        when(configuracionRepository.findByClave("inexistente")).thenReturn(Optional.empty());

        assertThat(configuracionService.getString(ConfiguracionService.CLAVE_HORA_EVALUACION, "07:00"))
                .isEqualTo("08:30");
        assertThat(configuracionService.getString("inexistente", "07:00"))
                .isEqualTo("07:00");
    }

    @Test
    void update_debeRechazarBooleanosInvalidos() {
        UpdateConfiguracionRequest request = new UpdateConfiguracionRequest();
        request.setValores(Map.of(ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO, "on"));

        assertThatThrownBy(() -> configuracionService.update(request, null, null))
                .hasMessageContaining("true o false");

        verify(configuracionRepository, never()).save(any());
    }

    @Test
    void update_debeGuardarBooleanoYActualizarCacheSinReiniciar() {
        ConfiguracionSistema config = ConfiguracionSistema.builder()
                .clave(ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO)
                .valor("true")
                .build();
        when(configuracionRepository.findByClave(ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO))
                .thenReturn(Optional.of(config));
        when(configuracionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateConfiguracionRequest request = new UpdateConfiguracionRequest();
        request.setValores(Map.of(ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO, "false"));

        assertThat(configuracionService.getBoolean(
                ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO, true)).isTrue();
        configuracionService.update(request, null, null);

        assertThat(configuracionService.getBoolean(
                ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO, true)).isFalse();
        assertThat(config.getValor()).isEqualTo("false");
    }

    @Test
    void update_debeRechazarHoraFueraDeFormato24Horas() {
        UpdateConfiguracionRequest request = new UpdateConfiguracionRequest();
        request.setValores(Map.of(ConfiguracionService.CLAVE_HORA_EVALUACION, "25:90"));

        assertThatThrownBy(() -> configuracionService.update(request, null, null))
                .hasMessageContaining("formato HH:mm");

        verify(configuracionRepository, never()).save(any());
    }

    @Test
    void update_debeMantenerDiasCriticosMenoresQueDiasProximos() {
        ConfiguracionSistema critico = ConfiguracionSistema.builder()
                .clave(ConfiguracionService.CLAVE_DIAS_CRITICO)
                .valor("30")
                .build();
        when(configuracionRepository.findByClave(ConfiguracionService.CLAVE_DIAS_CRITICO))
                .thenReturn(Optional.of(critico));
        UpdateConfiguracionRequest request = new UpdateConfiguracionRequest();
        request.setValores(Map.of(ConfiguracionService.CLAVE_DIAS_PROXIMO, "20"));

        assertThatThrownBy(() -> configuracionService.update(request, null, null))
                .hasMessageContaining("umbral critico debe ser menor");

        verify(configuracionRepository, never()).save(any());
    }
}