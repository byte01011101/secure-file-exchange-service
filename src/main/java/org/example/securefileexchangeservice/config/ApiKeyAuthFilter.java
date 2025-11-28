package org.example.securefileexchangeservice.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.example.securefileexchangeservice.security.SecurityContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.regex.Pattern;

@Component
public class ApiKeyAuthFilter implements Filter {

    private static final Pattern API_KEY_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]+$");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String apiKey = httpRequest.getHeader("X-API-Key");

        if (apiKey == null || apiKey.trim().isEmpty()) {
            ((HttpServletResponse) response).sendError(401, "Missing X-API-Key");
            return;
        }

        if (!API_KEY_PATTERN.matcher(apiKey).matches()) {
            ((HttpServletResponse) response).sendError(401, "Invalid X-API-Key format");
            return;
        }

        SecurityContext.setApiKey(apiKey);
        try {
            chain.doFilter(request, response);
        } finally {
            SecurityContext.clear();
        }
    }
}
