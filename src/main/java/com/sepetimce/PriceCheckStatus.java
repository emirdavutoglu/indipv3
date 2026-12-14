package com.sepetimce;

// Fiyat kontrol sonucunu ayrıntılı olarak ifade eder.
// lastCheckStatus sütununa enum adı yazılır; eski değerlerle geriye uyumludur.
public enum PriceCheckStatus {
    SUCCESS,            // Doğrulanmış fiyat okundu
    NOT_FOUND,          // Sayfada fiyat bulunamadı
    PRODUCT_MISMATCH,   // Sayfadaki ürün takip edilen ürünle eşleşmedi
    CURRENCY_UNVERIFIED,// Para birimi doğrulanamadı veya TRY değil
    SUSPICIOUS_PRICE,   // Fiyat makul aralık/değişim sınırlarını aştı
    BLOCKED_403,        // Mağaza erişimi reddetti (bot koruması)
    NOT_FOUND_404,      // Ürün sayfası bulunamadı
    TIMEOUT,            // Bağlantı zaman aşımı
    HTML_ERROR,         // Beklenmeyen HTML/yapı veya diğer HTTP hatası
    UNSUPPORTED,        // Mağaza için provider yok
    NOT_CHECKED,        // Henüz kontrol edilmedi
    FAILED              // Genel/başarısız durum (geriye uyumluluk)
}
