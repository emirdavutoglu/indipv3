package com.sepetimce;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class StoreUrlsTest {

    @Test
    void trendyolQueryVeFragmentTemizlenir() {
        String url = "https://www.trendyol.com/sony/wh-1000xm5-p-312097758"
                + "?boutiqueId=61&merchantId=275331#reviews";
        assertEquals(
                "https://www.trendyol.com/sony/wh-1000xm5-p-312097758",
                StoreUrls.normalizeProductUrl(url, "trendyol.com"));
    }

    @Test
    void trendyolQuerysizUrlAyniKalir() {
        String url = "https://www.trendyol.com/sony/wh-1000xm5-p-312097758";
        assertEquals(url, StoreUrls.normalizeProductUrl(url, "trendyol.com"));
    }

    @Test
    void digerMagazalarinUrlsiDegismez() {
        String url = "https://www.hepsiburada.com/urun?x=1#y";
        assertEquals(url, StoreUrls.normalizeProductUrl(url, "hepsiburada.com"));
    }

    @Test
    void trendyolGecersizVeDisAlanAdlariReddedilir() {
        assertNull(StoreUrls.normalizeProductUrl("javascript:alert(1)", "trendyol.com"));
        assertNull(StoreUrls.normalizeProductUrl("https://evil.com/x?y=1", "trendyol.com"));
        assertNull(StoreUrls.normalizeProductUrl(
                "https://www.trendyol.com.evil.com/x?y=1", "trendyol.com"));
        assertNull(StoreUrls.normalizeProductUrl("https://127.0.0.1/x?y=1", "trendyol.com"));
    }

    @Test
    void nullBosVeEksikDomainGuvenli() {
        assertNull(StoreUrls.normalizeProductUrl(null, "trendyol.com"));
        assertNull(StoreUrls.normalizeProductUrl("", "trendyol.com"));
        assertNull(StoreUrls.normalizeProductUrl("https://www.trendyol.com/x?y=1", null));
    }
}
