package com.sepetimce;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Üyelik değil: yalnızca yönetim işlemleri için tek anahtar. Anahtar boşsa kapalıdır.
@Component
public class AdminKeyFilter extends OncePerRequestFilter {

    @Value("${indip.admin-key:}")
    private String adminKey;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getServletPath();
        boolean write = !request.getMethod().equals("GET")
                && !request.getMethod().equals("HEAD");

        boolean admin = path.startsWith("/api/fiyat-kontrol")
                || path.startsWith("/api/bildirimler")
                || path.equals("/api/alarmlar") && !write
                || write && path.matches("/api/(urunler|teklifler|magazalar|discover)(/.*)?");

        if (admin && (adminKey.isBlank() || !adminKey.equals(request.getHeader("X-Admin-Key")))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
        chain.doFilter(request, response);
    }
}
