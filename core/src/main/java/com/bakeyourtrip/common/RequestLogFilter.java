package com.bakeyourtrip.common;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Gives every request an {@code X-Request-Id} (the caller's when it sent a usable one), puts {@code request_id}
 * and {@code channel} in the logging context and writes one structured line per request.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLogFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String PRINCIPAL_ATTRIBUTE = "byt.principal";
    public static final String MDC_REQUEST_ID = "request_id";
    public static final String MDC_CHANNEL = "channel";

    private static final Pattern USABLE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Logger LOG = LoggerFactory.getLogger("com.bakeyourtrip.request");

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String incoming = request.getHeader(HEADER);
        String requestId = incoming != null && USABLE_ID.matcher(incoming).matches() ? incoming : UUID.randomUUID().toString();
        String path = request.getRequestURI();
        String channel = path.startsWith("/ws") ? "soap" : "rest";
        MDC.put(MDC_REQUEST_ID, requestId);
        MDC.put(MDC_CHANNEL, channel);
        response.setHeader(HEADER, requestId);
        long started = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long millis = (System.nanoTime() - started) / 1_000_000;
            Object principal = request.getAttribute(PRINCIPAL_ATTRIBUTE);
            boolean probe = path.startsWith("/actuator");
            if (probe ? LOG.isDebugEnabled() : LOG.isInfoEnabled()) {
                Object[] args = {kv("path", path), kv("method", request.getMethod()), kv("status", response.getStatus()),
                    kv("duration_ms", millis), kv("principal", principal == null ? "-" : principal)};
                if (probe) {
                    LOG.debug("request", args);
                } else {
                    LOG.info("request", args);
                }
            }
            MDC.remove(MDC_REQUEST_ID);
            MDC.remove(MDC_CHANNEL);
        }
    }
}
