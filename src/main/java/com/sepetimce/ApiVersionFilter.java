package com.sepetimce;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * /api/v1/** isteklerini mevcut /api/** endpoint'lerine yönlendirir.
 * Böylece web ve gelecekteki iOS uygulaması aynı sürümlü API'yi kullanır;
 * mevcut endpoint'ler bozulmadan geriye dönük uyumluluk korunur.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class ApiVersionFilter extends OncePerRequestFilter {

    private static final String VERSIONED_PREFIX = "/api/v1/";
    private static final String BASE_PREFIX = "/api/";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI()
                .substring(request.getContextPath().length());

        if (path.startsWith(VERSIONED_PREFIX)) {
            String rewritten = BASE_PREFIX
                    + path.substring(VERSIONED_PREFIX.length());
            chain.doFilter(new VersionedRequest(request, rewritten), response);
        } else {
            chain.doFilter(request, response);
        }
    }

    private static final class VersionedRequest
            extends HttpServletRequestWrapper {

        private final String rewrittenPath;

        VersionedRequest(HttpServletRequest request, String rewrittenPath) {
            super(request);
            this.rewrittenPath = rewrittenPath;
        }

        @Override
        public String getRequestURI() {
            return getContextPath() + rewrittenPath;
        }

        @Override
        public String getServletPath() {
            return rewrittenPath;
        }

        @Override
        public String getPathInfo() {
            return null;
        }
    }
}
