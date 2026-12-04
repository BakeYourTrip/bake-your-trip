package com.bakeyourtrip.common;

import java.util.Collection;

import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Trace context is always honoured and logged. Spans are exported only when {@code OTEL_EXPORTER_OTLP_ENDPOINT}
 * is set; otherwise the exporter is replaced by one that drops them.
 */
@Configuration(proxyBeanMethods = false)
public class TracingConfig {

    @Bean
    static BeanPostProcessor otlpExporterSwitch(Environment env) {
        String endpoint = env.getProperty("OTEL_EXPORTER_OTLP_ENDPOINT", "");
        return new BeanPostProcessor() {
            @Override
            public Object postProcessBeforeInitialization(Object bean, String beanName) {
                if (endpoint.isBlank() && "otlpHttpSpanExporter".equals(beanName)) {
                    return new DiscardingExporter();
                }
                return bean;
            }
        };
    }

    static final class DiscardingExporter implements SpanExporter {

        @Override
        public CompletableResultCode export(Collection<SpanData> spans) {
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode flush() {
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode shutdown() {
            return CompletableResultCode.ofSuccess();
        }
    }
}
