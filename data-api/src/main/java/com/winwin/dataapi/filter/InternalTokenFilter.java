package com.winwin.dataapi.filter;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class InternalTokenFilter extends OncePerRequestFilter {
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    private final String expectedToken;

    InternalTokenFilter(@Value("${INTERNAL_TOKEN:}") String token) {
        if (token.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must be configured and nonblank");
        }
        expectedToken = token;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var headers = request.getHeaders(INTERNAL_TOKEN_HEADER);
        if (!headers.hasMoreElements() || !expectedToken.equals(headers.nextElement()) || headers.hasMoreElements()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }
}
