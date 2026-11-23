package com.capgemini.test.code.adapter.in.web;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {
  private static final Logger LOGGER = LoggerFactory.getLogger(RequestLoggingFilter.class);
  private static final String CORRELATION_ID = "correlationId";
  private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

  @Value("${app.logging.slow-request-threshold-ms}")
  private long slowRequestThresholdMs;

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String correlationId = UUID.randomUUID().toString();
    String method = request.getMethod();
    String path = request.getRequestURI();
    long startedAt = System.nanoTime();

    MDC.put(CORRELATION_ID, correlationId);
    response.setHeader(CORRELATION_ID_HEADER, correlationId);

    try {
      LOGGER.debug("HTTP request started: method={} path={}", method, path);
      filterChain.doFilter(request, response);
      long durationMs = elapsedMillis(startedAt);
      if (response.getStatus() >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR
          || durationMs >= slowRequestThresholdMs) {
        LOGGER.info(
            "HTTP request completed: method={} path={} status={} durationMs={}",
            method,
            path,
            response.getStatus(),
            durationMs);
      } else {
        LOGGER.debug(
            "HTTP request completed: method={} path={} status={} durationMs={}",
            method,
            path,
            response.getStatus(),
            durationMs);
      }
    } catch (IOException | ServletException | RuntimeException exception) {
      LOGGER.error(
          "HTTP request failed: method={} path={} durationMs={}",
          method,
          path,
          elapsedMillis(startedAt),
          exception);
      throw exception;
    } finally {
      MDC.remove(CORRELATION_ID);
    }
  }

  private long elapsedMillis(long startedAt) {
    return (System.nanoTime() - startedAt) / 1_000_000;
  }
}
