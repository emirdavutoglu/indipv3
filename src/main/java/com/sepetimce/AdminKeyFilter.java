package com.sepetimce;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Üyelik değil: yalnızca yönetim işlemleri için tek anahtar. Anahtar boşsa kapalıdır.
// /api/v1/** istekleri normalize edilerek aynı kurallara tabi tutulur;
// böylece sürümlü yol üzerinden yetki atlatılamaz.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AdminKeyFilter extends OncePerRequestFilter {

    @Value("${indip.admin-key:}")
    private String adminKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = normalize(request.getServletPath());
        boolean write = !request.getMethod().equals("GET")
                && !request.getMethod().equals("HEAD");

        boolean admin = path.startsWith("/api/fiyat-kontrol")
                || path.startsWith("/api/bildirimler")
                || path.startsWith("/api/bildirim-cihazlari")
                || path.equals("/api/alarmlar")
                || write && path.matches("/api/(urunler|teklifler|magazalar|discover)(/.*)?");

        if (admin && !keyMatches(request.getHeader("X-Admin-Key"))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        chain.doFilter(request, response);
    }

    // Zamanlama saldırısına karşı sabit süreli karşılaştırma.
    private boolean keyMatches(String provided) {
        if (adminKey.isBlank() || provided == null) {
            return false;
        }
        return MessageDigest.isEqual(
                adminKey.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8));
    }

    // /api/v1/x -> /api/x ; diğer yollar aynen döner.
    // ApiVersionFilter'dan bağımsız çalışır; güvenlik kararı sürümden etkilenmez.
    static String normalize(String path) {
        if (path != null && path.startsWith("/api/v1/")) {
            return "/api/" + path.substring("/api/v1/".length());
        }
        return path;
    }
}
