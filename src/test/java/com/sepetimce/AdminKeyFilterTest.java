package com.sepetimce;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// AdminKeyFilter: /api ve /api/v1 yollarında aynı kurallar geçerli olmalı.
class AdminKeyFilterTest {

    private static final String ANAHTAR = "gizli-anahtar";

    private AdminKeyFilter filter;

    @BeforeEach
    void setUp() {
        filter = new AdminKeyFilter();
        ReflectionTestUtils.setField(filter, "adminKey", ANAHTAR);
    }

    private HttpServletRequest istek(String method, String path, String key) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getServletPath()).thenReturn(path);
        when(request.getMethod()).thenReturn(method);
        when(request.getHeader("X-Admin-Key")).thenReturn(key);
        return request;
    }

    private void calistir(String method, String path, String key,
                          HttpServletResponse response, FilterChain chain)
            throws Exception {
        filter.doFilterInternal(istek(method, path, key), response, chain);
    }

    @Test
    void adminYollariAnahtarsizGecemez() throws Exception {
        String[][] durumlar = {
                {"POST", "/api/urunler"},
                {"POST", "/api/v1/urunler"},
                {"DELETE", "/api/teklifler/5"},
                {"DELETE", "/api/v1/teklifler/5"},
                {"GET", "/api/alarmlar"},
                {"GET", "/api/v1/alarmlar"},
                {"GET", "/api/fiyat-kontrol/test"},
                {"GET", "/api/v1/fiyat-kontrol/test"},
                {"POST", "/api/alarmlar"},
                {"GET", "/api/bildirim-cihazlari"},
                {"POST", "/api/bildirim-cihazlari"},
                {"DELETE", "/api/bildirim-cihazlari"},
                {"POST", "/api/discover/kaydet/123"},
                {"POST", "/api/v1/discover/kaydet/123"},
        };

        for (String[] d : durumlar) {
            HttpServletResponse response = mock(HttpServletResponse.class);
            FilterChain chain = mock(FilterChain.class);

            calistir(d[0], d[1], null, response, chain);

            verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED);
            verify(chain, never()).doFilter(any(), any());
        }
    }

    @Test
    void dogruAnahtarlaAdminYollariGecer() throws Exception {
        String[][] durumlar = {
                {"POST", "/api/urunler"},
                {"POST", "/api/v1/urunler"},
                {"GET", "/api/alarmlar"},
                {"GET", "/api/v1/alarmlar"},
        };

        for (String[] d : durumlar) {
            HttpServletResponse response = mock(HttpServletResponse.class);
            FilterChain chain = mock(FilterChain.class);

            calistir(d[0], d[1], ANAHTAR, response, chain);

            verify(response, never()).sendError(anyInt());
            verify(chain).doFilter(any(), any());
        }
    }

    @Test
    void herkeseAcikYollarAnahtarsizGecer() throws Exception {
        String[][] durumlar = {
                {"GET", "/api/urunler"},
                {"GET", "/api/v1/urunler"},
                {"GET", "/api/alarmlar/urun/5"},
                {"GET", "/api/v1/alarmlar/urun/5"},
                {"POST", "/api/favoriler"},
                {"GET", "/api/firsatlar"},
        };

        for (String[] d : durumlar) {
            HttpServletResponse response = mock(HttpServletResponse.class);
            FilterChain chain = mock(FilterChain.class);

            calistir(d[0], d[1], null, response, chain);

            verify(response, never()).sendError(anyInt());
            verify(chain).doFilter(any(), any());
        }
    }

    @Test
    void yanlisAnahtarReddedilir() throws Exception {
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);

        calistir("POST", "/api/v1/urunler", "yanlis-anahtar", response, chain);

        verify(response).sendError(HttpServletResponse.SC_UNAUTHORIZED);
        verify(chain, never()).doFilter(any(), any());
    }
}
