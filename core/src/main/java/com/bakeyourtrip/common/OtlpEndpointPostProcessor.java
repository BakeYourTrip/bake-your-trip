package com.bakeyourtrip.common;

import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Maps {@code OTEL_EXPORTER_OTLP_ENDPOINT} (a base URL such as {@code http://collector:4318}, empty when tracing
 * export is off) to the property the exporter reads.
 */
public class OtlpEndpointPostProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String base = environment.getProperty("OTEL_EXPORTER_OTLP_ENDPOINT", "").trim();
        String endpoint;
        if (base.isEmpty()) {
            endpoint = "http://localhost:4318/v1/traces";
        } else {
            endpoint = base.endsWith("/v1/traces") ? base : (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/v1/traces";
        }
        environment.getPropertySources().addLast(new MapPropertySource("byt-otlp-endpoint",
                Map.of("management.otlp.tracing.endpoint", endpoint)));
    }
}
