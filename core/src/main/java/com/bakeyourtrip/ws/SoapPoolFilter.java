package com.bakeyourtrip.ws;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Runs SOAP calls on the dedicated worker pool. Time spent waiting in the queue adds to the call's latency; when the
 * queue is full the caller gets a plain HTML maintenance page with status 503.
 */
public class SoapPoolFilter extends OncePerRequestFilter {

    static final String MAINTENANCE_PAGE = """
            <!DOCTYPE html>
            <html lang="en">
            <head><meta charset="utf-8"><title>Service temporarily unavailable</title></head>
            <body>
            <h1>Service temporarily unavailable</h1>
            <p>BakeYourTrip is undergoing scheduled maintenance. Please try again in a few minutes.</p>
            </body>
            </html>
            """;

    private final SoapWorkerPool pool;

    public SoapPoolFilter(SoapWorkerPool pool) {
        this.pool = pool;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Map<String, String> context = MDC.getCopyOfContextMap();
        Future<?> work;
        try {
            work = pool.submit(() -> {
                if (context != null) {
                    MDC.setContextMap(context);
                }
                try {
                    chain.doFilter(request, response);
                } catch (IOException | ServletException e) {
                    throw new WrappedFailure(e);
                } finally {
                    MDC.clear();
                }
            });
        } catch (RejectedExecutionException e) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            response.setContentType("text/html;charset=UTF-8");
            response.setHeader("Retry-After", "60");
            response.getOutputStream().write(MAINTENANCE_PAGE.getBytes(StandardCharsets.UTF_8));
            return;
        }
        try {
            work.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            work.cancel(true);
            throw new ServletException(e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof WrappedFailure wrapped) {
                cause = wrapped.getCause();
            }
            if (cause instanceof IOException io) {
                throw io;
            }
            if (cause instanceof ServletException servlet) {
                throw servlet;
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new ServletException(cause);
        }
    }

    private static final class WrappedFailure extends RuntimeException {
        WrappedFailure(Throwable cause) {
            super(cause);
        }
    }
}
