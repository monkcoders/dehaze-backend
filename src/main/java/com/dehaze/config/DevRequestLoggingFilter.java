package com.dehaze.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Profile("dev")
@Slf4j
public class DevRequestLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        try {
            filterChain.doFilter(wrappedRequest, response);
        } finally {
            logRequest(wrappedRequest);
        }
    }

    private void logRequest(ContentCachingRequestWrapper request) {
        try {
            String method = request.getMethod();
            String uri = request.getRequestURI();
            String query = request.getQueryString();
            String payload = "";
            byte[] buf = request.getContentAsByteArray();
            if (buf.length > 0) {
                int length = Math.min(buf.length, 4096);
                payload = new String(buf, 0, length, StandardCharsets.UTF_8);
                if (buf.length > length) payload += "...[truncated]";
            }
            if (query != null) uri = uri + "?" + query;
            log.info("[REQUEST] {} {} payload={} ", method, uri, payload);
        } catch (Exception e) {
            log.debug("Failed to log request", e);
        }
    }
}
