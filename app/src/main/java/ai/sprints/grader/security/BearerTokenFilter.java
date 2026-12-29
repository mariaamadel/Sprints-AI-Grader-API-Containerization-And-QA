package ai.sprints.grader.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Requires a bearer token on /api/v1/**. The token is validated for shape only: this
 * handover does not include the client's identity provider, and the Postman pre-request
 * script mints a mock token of exactly this shape. Replace this filter with the real
 * resource-server configuration when the IdP is available.
 */
@Component
public class BearerTokenFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        if (path.startsWith("/api/v1")) {
            String header = request.getHeader("Authorization");
            if (header == null || !header.matches("^Bearer\\s+\\S+$")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"error\":\"UNAUTHORIZED\",\"message\":\"A bearer token is required. The Postman pre-request script generates one.\"}");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
