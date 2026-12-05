package com.medicalstore.pos.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.medicalstore.pos.dto.request.UpdateConfiguracionRequest;
import com.medicalstore.pos.dto.response.ConfiguracionResponse;
import com.medicalstore.pos.entity.Auditoria;
import com.medicalstore.pos.entity.ConfiguracionSistema;
import com.medicalstore.pos.entity.Usuario;
import com.medicalstore.pos.repository.ConfiguracionSistemaRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * M11 Configuracion: parametros globales del sistema.
 * Solo el Jefe de Farmacia puede modificarlos y todo cambio queda auditado (RN04, RN06).
 * Usa Caffeine cache para evitar consultas repetidas a BD en getInt/getBoolean.
 */
@Service
public class ConfiguracionService {
    
    // Claves de parametros globales
    public static final String CLAVE_DIAS_CRITICO = "vencimiento.dias.critico";
    public static final String CLAVE_DIAS_PROXIMO = "vencimiento.dias.proximo";
    public static final String CLAVE_TIMEOUT_SESION = "sesion.timeout.minutos";
    public static final String CLAVE_HORA_EVALUACION = "alertas.hora.evaluacion";
    public static final String CLAVE_ORDEN_SUGERIDA_AUTO = "orden.sugerida.automatica";
    public static final String CLAVE_PERMITIR_EXCEPCION_FEFO = "fefo.permitir.excepcion";
    public static final String CLAVE_AUDITORIA_RETENCION_DIAS = "auditoria.retencion.dias";
    
    // Valores por defecto (RN04: umbrales 30/60 validados con el docente)
    public static final int DEFAULT_DIAS_CRITICO = 30;
    public static final int DEFAULT_DIAS_PROXIMO = 60;
    public static final int DEFAULT_TIMEOUT_SESION = 30;
    public static final String DEFAULT_HORA_EVALUACION_ALERTAS = "07:00";
    public static final boolean DEFAULT_ORDEN_SUGERIDA_AUTO = true;
    public static final boolean DEFAULT_PERMITIR_EXCEPCION_FEFO = true;
    public static final int DEFAULT_AUDITORIA_RETENCION_DIAS = 90;
    
    private final ConfiguracionSistemaRepository configuracionRepository;
    private final AuditoriaService auditoriaService;
    
    // Cache: expira a los 5 min, max 100 entradas
    private final Cache<String, Object> configCache = Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .build();
    
    public ConfiguracionService(ConfiguracionSistemaRepository configuracionRepository,
                                AuditoriaService auditoriaService) {
        this.configuracionRepository = configuracionRepository;
        this.auditoriaService = auditoriaService;
    }
    
    /**
     * Devuelve el valor numerico de un parametro o el valor por defecto si no existe.
     * Usa cache para evitar consultas repetidas a BD.
     */
    @Transactional(readOnly = true)
    public int getInt(String clave, int porDefecto) {
        return (Integer) configCache.get(clave + ":int:" + porDefecto, k -> 
            configuracionRepository.findByClave(clave)
                    .map(c -> {
                        try {
                            return Integer.parseInt(c.getValor().trim());
                        } catch (NumberFormatException e) {
                            return porDefecto;
                        }
                    })
                    .orElse(porDefecto)
        );
    }
    
    @Transactional(readOnly = true)
    public boolean getBoolean(String clave, boolean porDefecto) {
        return (Boolean) configCache.get(clave + ":bool:" + porDefecto, k ->
            configuracionRepository.findByClave(clave)
                    .map(c -> Boolean.parseBoolean(c.getValor().trim()))
                    .orElse(porDefecto)
        );
    }
    
    /**
     * Dias del semaforo critico (ROJO). RN04 validado en 30.
     */
    @Transactional(readOnly = true)
    public int getDiasCritico() {
        return getInt(CLAVE_DIAS_CRITICO, DEFAULT_DIAS_CRITICO);
    }
    
    /**
     * Dias del semaforo proximo a vencer (AMBAR). RN04 validado en 60.
     */
    @Transactional(readOnly = true)
    public int getDiasProximo() {
        return getInt(CLAVE_DIAS_PROXIMO, DEFAULT_DIAS_PROXIMO);
    }

    @Transactional(readOnly = true)
    public String getString(String clave, String porDefecto) {
        return (String) configCache.get(clave + ":string:" + porDefecto, k ->
                configuracionRepository.findByClave(clave)
                        .map(c -> c.getValor().trim())
                        .filter(valor -> !valor.isEmpty())
                        .orElse(porDefecto)
        );
    }

    /**
     * Dias de retencion de auditoria. Default 90 dias.
     */
    @Transactional(readOnly = true)
    public int getAuditoriaRetencionDias() {
        return getInt(CLAVE_AUDITORIA_RETENCION_DIAS, DEFAULT_AUDITORIA_RETENCION_DIAS);
    }
    
    @Transactional(readOnly = true)
    public List<ConfiguracionResponse> getAll() {
        return configuracionRepository.findAllByOrderByClaveAsc().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
    
    @Transactional
    public List<ConfiguracionResponse> update(UpdateConfiguracionRequest request, Usuario user, HttpServletRequest httpRequest) {
        List<ConfiguracionResponse> actualizados = new java.util.ArrayList<>();

        request.getValores().forEach(this::validar);
        validarUmbrales(request.getValores());
        
        for (Map.Entry<String, String> entry : request.getValores().entrySet()) {
            String clave = entry.getKey();
            String valor = entry.getValue().trim();
            if (esParametroBooleano(clave)) {
                valor = valor.toLowerCase(java.util.Locale.ROOT);
            }
            
            ConfiguracionSistema config = configuracionRepository.findByClave(clave)
                    .orElseGet(() -> ConfiguracionSistema.builder()
                            .clave(clave)
                            .descripcion(clave)
                            .activo(true)
                            .build());
            
            String valorAnterior = config.getValor();
            config.setValor(valor);
            config.setUpdatedBy(user != null ? user.getId() : null);
            ConfiguracionSistema guardada = configuracionRepository.save(config);
            
            auditoriaService.log(Auditoria.Accion.CONFIGURACION_ACTUALIZADA, user, "Configuracion", 
                    clave, "Parametro actualizado: " + clave,
                    valorAnterior, valor, httpRequest);
            
            actualizados.add(mapToResponse(guardada));
        }
        
        // Invalidate cache for updated keys
        for (String clave : request.getValores().keySet()) {
            configCache.asMap().keySet().removeIf(cacheKey -> cacheKey.startsWith(clave + ":"));
        }
        
        return actualizados;
    }
    
    private void validar(String clave, String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new RuntimeException("El valor del parametro " + clave + " no puede estar vacio");
        }

        if (esParametroNumerico(clave)) {
            try {
                int valorNumerico = Integer.parseInt(valor.trim());
                if (valorNumerico <= 0) {
                    throw new RuntimeException("El parametro " + clave + " debe ser mayor a cero");
                }
            } catch (NumberFormatException e) {
                throw new RuntimeException("El parametro " + clave + " debe ser numerico");
            }
        }

        if (esParametroBooleano(clave)
                && !"true".equalsIgnoreCase(valor.trim())
                && !"false".equalsIgnoreCase(valor.trim())) {
            throw new RuntimeException("El parametro " + clave + " debe ser true o false");
        }

        if (CLAVE_HORA_EVALUACION.equals(clave)
                && !valor.trim().matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            throw new RuntimeException("La hora de evaluacion debe tener el formato HH:mm");
        }
    }

    private void validarUmbrales(Map<String, String> valores) {
        if (!valores.containsKey(CLAVE_DIAS_CRITICO) && !valores.containsKey(CLAVE_DIAS_PROXIMO)) {
            return;
        }

        int diasCritico = valorNumericoActualizado(
                CLAVE_DIAS_CRITICO, valores, DEFAULT_DIAS_CRITICO);
        int diasProximo = valorNumericoActualizado(
                CLAVE_DIAS_PROXIMO, valores, DEFAULT_DIAS_PROXIMO);
        if (diasCritico >= diasProximo) {
            throw new RuntimeException("El umbral critico debe ser menor que el umbral de proximo a vencer");
        }
    }

    private int valorNumericoActualizado(String clave, Map<String, String> valores, int porDefecto) {
        String valor = valores.get(clave);
        if (valor != null) {
            return Integer.parseInt(valor.trim());
        }
        return getInt(clave, porDefecto);
    }

    private boolean esParametroNumerico(String clave) {
        return CLAVE_DIAS_CRITICO.equals(clave)
                || CLAVE_DIAS_PROXIMO.equals(clave)
                || CLAVE_TIMEOUT_SESION.equals(clave)
                || CLAVE_AUDITORIA_RETENCION_DIAS.equals(clave);
    }

    private boolean esParametroBooleano(String clave) {
        return CLAVE_ORDEN_SUGERIDA_AUTO.equals(clave)
                || CLAVE_PERMITIR_EXCEPCION_FEFO.equals(clave);
    }
    
    private ConfiguracionResponse mapToResponse(ConfiguracionSistema c) {
        return ConfiguracionResponse.builder()
                .id(c.getId())
                .clave(c.getClave())
                .valor(c.getValor())
                .descripcion(c.getDescripcion())
                .activo(c.getActivo())
                .categoria(categoriaDe(c.getClave()))
                .tipoDato(tipoDatoDe(c.getValor()))
                .updatedAt(c.getUpdatedAt())
                .build();
    }
    
    private String categoriaDe(String clave) {
        if (clave.startsWith("vencimiento")) return "Semaforo de vencimiento";
        if (clave.startsWith("sesion")) return "Seguridad";
        if (clave.startsWith("alertas")) return "Alertas";
        if (clave.startsWith("orden")) return "Abastecimiento";
        if (clave.startsWith("fefo")) return "Dispensacion";
        if (clave.startsWith("auditoria")) return "Auditoria";
        return "General";
    }
    
    private String tipoDatoDe(String valor) {
        if (valor == null) return "TEXTO";
        if (valor.equalsIgnoreCase("true") || valor.equalsIgnoreCase("false")) return "BOOLEANO";
        try {
            Integer.parseInt(valor.trim());
            return "NUMERO";
        } catch (NumberFormatException e) {
            return "TEXTO";
        }
    }
    
    /**
     * Mapa de umbrales vigente, util para respuestas que incluyen el semaforo aplicado.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getSemaforoVigente() {
        Map<String, Object> semaforo = new LinkedHashMap<>();
        semaforo.put("diasCritico", getDiasCritico());
        semaforo.put("diasProximo", getDiasProximo());
        return semaforo;
    }

    @Transactional(readOnly = true)
    public java.math.BigDecimal getBigDecimal(String clave, java.math.BigDecimal porDefecto) {
        return (java.math.BigDecimal) configCache.get(clave + ":decimal:" + porDefecto, k ->
            configuracionRepository.findByClave(clave)
                    .map(c -> {
                        try {
                            return new java.math.BigDecimal(c.getValor().trim());
                        } catch (NumberFormatException e) {
                            return porDefecto;
                        }
                    })
                    .orElse(porDefecto)
        );
    }
}
