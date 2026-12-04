package com.medicalstore.pos.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.jvm.JvmMemoryMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmGcMetrics;
import io.micrometer.core.instrument.binder.jvm.JvmThreadMetrics;
import io.micrometer.core.instrument.binder.system.ProcessorMetrics;
import io.micrometer.core.instrument.binder.system.FileDescriptorMetrics;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Instant;

/**
 * Configuración de Actuator para métricas y health checks.
 * Expone endpoints de monitoreo sin afectar la lógica de negocio.
 */
@Configuration
public class ActuatorConfig {

    /**
     * Registra métricas JVM adicionales si no están registradas automáticamente.
     */
    @Bean
    public MeterRegistryCustomizer<MeterRegistry> meterRegistryCustomizer() {
        return registry -> {
            new JvmMemoryMetrics().bindTo(registry);
            new JvmGcMetrics().bindTo(registry);
            new JvmThreadMetrics().bindTo(registry);
            new ProcessorMetrics().bindTo(registry);
            new FileDescriptorMetrics().bindTo(registry);
        };
    }

    /**
     * Información de build y versión en endpoint /actuator/info.
     */
    @Bean
    public InfoContributor buildInfoContributor(
            ObjectProvider<BuildProperties> buildPropertiesProvider,
            ObjectProvider<GitProperties> gitPropertiesProvider) {
        BuildProperties buildProperties = buildPropertiesProvider.getIfAvailable();
        GitProperties gitProperties = gitPropertiesProvider.getIfAvailable();
        return builder -> {
            if (buildProperties != null) {
                builder.withDetail("version", buildProperties.getVersion())
                       .withDetail("artifact", buildProperties.getArtifact())
                       .withDetail("group", buildProperties.getGroup())
                       .withDetail("build-time", buildProperties.getTime().toString());
            }
            if (gitProperties != null) {
                builder.withDetail("git.commit.id", gitProperties.getShortCommitId())
                       .withDetail("git.branch", gitProperties.getBranch())
                       .withDetail("git.commit.time", gitProperties.getCommitTime().toString());
            }
            builder.withDetail("build-time", Instant.now().toString());
        };
    }
}