package com.medicalstore.pos.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ConfiguracionInicializadorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void run_insertaParametrosInicialesSinSobrescribirValoresExistentes() {
        ConfiguracionInicializador inicializador = new ConfiguracionInicializador(jdbcTemplate);

        inicializador.run(null);

        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Object[]> parametrosCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcTemplate, times(7)).update(sqlCaptor.capture(), parametrosCaptor.capture());
        assertThat(sqlCaptor.getAllValues()).allMatch(sql -> sql.contains("ON CONFLICT (clave) DO NOTHING"));
        assertThat(sqlCaptor.getAllValues())
                .allMatch(sql -> sql.contains("created_at") && sql.contains("CURRENT_TIMESTAMP"));
        assertThat(parametrosCaptor.getAllValues())
                .anySatisfy(parametros -> assertThat(parametros).contains("auditoria.retencion.dias", "90"));
    }

    @Test
    void run_usaValoresBaseDelSemaforo() {
        ConfiguracionInicializador inicializador = new ConfiguracionInicializador(jdbcTemplate);

        inicializador.run(null);

        ArgumentCaptor<Object[]> parametrosCaptor = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcTemplate, times(7)).update(anyString(), parametrosCaptor.capture());
        assertThat(parametrosCaptor.getAllValues())
                .anySatisfy(parametros -> assertThat(parametros)
                        .contains("vencimiento.dias.critico", "30"));
        assertThat(parametrosCaptor.getAllValues())
                .anySatisfy(parametros -> assertThat(parametros)
                        .contains("vencimiento.dias.proximo", "60"));
    }
}
