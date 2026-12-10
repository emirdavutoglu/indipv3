package com.sepetimce;

import java.net.URI;

// Sunucu yalnızca mağazanın kendi adresine istek atsın (SSRF ve javascript: engeli)
final class StoreUrls {

    static boolean belongsTo(String url, String domain) {
        if (url == null || domain == null) return false;
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            if (host == null || uri.getUserInfo() != null) return false;
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    && !"http".equalsIgnoreCase(uri.getScheme())) return false;
            host = host.toLowerCase(java.util.Locale.ROOT);
            return host.equals(domain) || host.endsWith("." + domain);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
