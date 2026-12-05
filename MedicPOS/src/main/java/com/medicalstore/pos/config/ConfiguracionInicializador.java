package com.medicalstore.pos.config;

import com.medicalstore.pos.service.ConfiguracionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConfiguracionInicializador implements ApplicationRunner {

    private static final String INSERTAR_SI_NO_EXISTE = """
            INSERT INTO farmamed.configuracion_sistema (clave, valor, descripcion, activo, created_at)
            VALUES (?, ?, ?, TRUE, CURRENT_TIMESTAMP)
            ON CONFLICT (clave) DO NOTHING
            """;

    private static final List<Parametro> PARAMETROS = List.of(
            new Parametro(ConfiguracionService.CLAVE_DIAS_CRITICO, "30",
                    "Dias de anticipacion para alerta roja de vencimiento."),
            new Parametro(ConfiguracionService.CLAVE_DIAS_PROXIMO, "60",
                    "Dias de anticipacion para alerta ambar de vencimiento."),
            new Parametro(ConfiguracionService.CLAVE_TIMEOUT_SESION, "30",
                    "Minutos de inactividad antes de cerrar la sesion."),
            new Parametro(ConfiguracionService.CLAVE_HORA_EVALUACION,
                    ConfiguracionService.DEFAULT_HORA_EVALUACION_ALERTAS,
                    "Hora diaria de evaluacion de alertas, formato HH:mm."),
            new Parametro(ConfiguracionService.CLAVE_ORDEN_SUGERIDA_AUTO,
                    String.valueOf(ConfiguracionService.DEFAULT_ORDEN_SUGERIDA_AUTO),
                    "Calcula sugerencias de compra al alcanzar stock critico."),
            new Parametro(ConfiguracionService.CLAVE_PERMITIR_EXCEPCION_FEFO,
                    String.valueOf(ConfiguracionService.DEFAULT_PERMITIR_EXCEPCION_FEFO),
                    "Permite al Jefe de Farmacia autorizar una excepcion FEFO."),
            new Parametro(ConfiguracionService.CLAVE_AUDITORIA_RETENCION_DIAS,
                    String.valueOf(ConfiguracionService.DEFAULT_AUDITORIA_RETENCION_DIAS),
                    "Dias de retencion de los registros de auditoria.")
    );

    private final JdbcTemplate jdbcTemplate;

    public ConfiguracionInicializador(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (Parametro parametro : PARAMETROS) {
            jdbcTemplate.update(INSERTAR_SI_NO_EXISTE,
                    parametro.clave(), parametro.valor(), parametro.descripcion());
        }
    }

    private record Parametro(String clave, String valor, String descripcion) {
    }
}
