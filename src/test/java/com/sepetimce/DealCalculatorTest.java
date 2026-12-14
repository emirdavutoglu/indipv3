package com.sepetimce;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DealCalculatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 12, 0);

    private void check(boolean deal, double a, double b, double c) {
        var points = List.of(new DealCalculator.Point(a, NOW.minusDays(40)),
                new DealCalculator.Point(b, NOW.minusDays(10)),
                new DealCalculator.Point(c, NOW));
        assertEquals(deal, DealCalculator.evaluate(points).isPresent());
    }

    @Test
    void kurallar() {
        // eski fiyat, zam, indirim
        check(false, 1000, 1500, 1000);
        // gerçek düşüş
        check(true, 1000, 1000, 800);
        // küçük düşüş
        check(false, 1000, 1000, 960);
    }

    @Test
    void sinirDurumlari() {
        // Tam %10 düşüş ve 50 TL üzeri: fırsat sayılır
        check(true, 1000, 1000, 900);

        // Tam 50 TL düşüş ama oran %10'un altında: sayılmaz
        check(false, 1000, 1000, 950);

        // 50 TL altı düşüş: sayılmaz
        check(false, 1000, 1000, 990);

        // Referans 30 gün penceresi dışında kalan eski fiyata göre
        // hesaplanmamalı: 40 gün önceki 800 TL pencere dışında,
        // güncel 850 TL "indirim" değil.
        var noktalar = List.of(
                new DealCalculator.Point(800, NOW.minusDays(40)),
                new DealCalculator.Point(1000, NOW.minusDays(20)),
                new DealCalculator.Point(850, NOW));
        assertEquals(false, DealCalculator.evaluate(noktalar).isPresent());
    }

    @Test
    void yetersizGecmisFirsatSayilmaz() {
        // Tek nokta
        assertEquals(false, DealCalculator.evaluate(List.of(
                new DealCalculator.Point(1000, NOW))).isPresent());

        // Boş liste
        assertEquals(false, DealCalculator.evaluate(List.of()).isPresent());

        // 14 günden az geçmiş: 1000 -> 800 düşüşü olsa bile sayılmaz
        var kisaGecmis = List.of(
                new DealCalculator.Point(1000, NOW.minusDays(5)),
                new DealCalculator.Point(800, NOW));
        assertEquals(false, DealCalculator.evaluate(kisaGecmis).isPresent());
    }

    @Test
    void guncelFiyatReferanstanYuksekseFirsatYok() {
        // 1000 -> 1200 -> 1100: güncel fiyat hâlâ referansın üstünde
        var noktalar = List.of(
                new DealCalculator.Point(1000, NOW.minusDays(40)),
                new DealCalculator.Point(1200, NOW.minusDays(10)),
                new DealCalculator.Point(1100, NOW));
        assertEquals(false, DealCalculator.evaluate(noktalar).isPresent());
    }

    @Test
    void icIpVeLocalhostReddedilir() {
        // Alan adı mağaza alanıyla eşleşse bile iç IP'lere istek atılamaz
        assertEquals(false, StoreUrls.belongsTo("http://127.0.0.1/urun", "127.0.0.1"));
        assertEquals(false, StoreUrls.belongsTo("http://192.168.1.1/urun", "192.168.1.1"));
        assertEquals(false, StoreUrls.belongsTo("http://10.0.0.5/urun", "10.0.0.5"));
        assertEquals(false, StoreUrls.belongsTo("http://169.254.1.1/urun", "169.254.1.1"));
        assertEquals(false, StoreUrls.belongsTo("http://[::1]/urun", "::1"));
        assertEquals(false, StoreUrls.belongsTo("http://localhost/urun", "localhost"));
        assertEquals(false, StoreUrls.belongsTo("http://foo.localhost/urun", "foo.localhost"));
    }

    @Test
    void dnsCozumlemesiOzelIpReddedilir() {
        // localhost ve iç IP'ler genel adrese çözülmez
        assertEquals(false, StoreUrls.resolvesToPublicAddresses("http://localhost/x"));
        assertEquals(false, StoreUrls.resolvesToPublicAddresses("http://127.0.0.1/x"));
        assertEquals(false, StoreUrls.resolvesToPublicAddresses("http://192.168.1.1/x"));
        // Çözümlenemeyen alan adı fail-closed reddedilir
        assertEquals(false, StoreUrls.resolvesToPublicAddresses(
                "http://olmayan-alan-adi-xyz-123.invalid/x"));
        // Geçersiz URL
        assertEquals(false, StoreUrls.resolvesToPublicAddresses(null));
        assertEquals(false, StoreUrls.resolvesToPublicAddresses("javascript:alert(1)"));
    }

    @Test
    void yalnizcaMagazaAdresiKabulEdilir() {
        assertEquals(true, StoreUrls.belongsTo("https://www.trendyol.com/x", "trendyol.com"));
        for (String url : new String[]{"http://localhost:8080", "javascript:alert(1)",
                "https://trendyol.com.kotu.com", "https://trendyol.com@10.0.0.1/"}) {
            assertEquals(false, StoreUrls.belongsTo(url, "trendyol.com"));
        }
    }
}
