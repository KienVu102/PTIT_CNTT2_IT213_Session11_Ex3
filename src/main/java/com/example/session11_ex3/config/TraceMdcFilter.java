package com.example.session11_ex3.config;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TraceMdcFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(TraceMdcFilter.class);
    private static final String TRACE_ID_KEY = "trace_id";
    private static final String TRACEPARENT_HEADER = "traceparent";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        SpanContext spanContext = Span.current().getSpanContext();
        String traceId = spanContext.isValid()
                ? spanContext.getTraceId()
                : extractTraceIdFromTraceparent(request.getHeader(TRACEPARENT_HEADER));

        if (traceId != null) {
            MDC.put(TRACE_ID_KEY, traceId);
        }

        try {
            log.info("Filter started request {} {}", request.getMethod(), request.getRequestURI());
            filterChain.doFilter(request, response);
            log.info("Filter completed request with status {}", response.getStatus());
        } finally {
            MDC.clear();
        }
    }

    private String extractTraceIdFromTraceparent(String traceparent) {
        if (traceparent == null || traceparent.isBlank()) {
            return null;
        }

        String[] parts = traceparent.split("-");
        if (parts.length < 4) {
            return null;
        }

        String traceId = parts[1];
        if (traceId.matches("[0-9a-f]{32}") && !traceId.equals("00000000000000000000000000000000")) {
            return traceId;
        }

        return null;
    }
}
