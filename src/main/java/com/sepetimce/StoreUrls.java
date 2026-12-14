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
            if (isLocalOrPrivateIp(host)) return false;
            return host.equals(domain) || host.endsWith("." + domain);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    // IP literal (IPv4/IPv6) veya localhost ise iç ağa erişimi engelle.
    // Alan adı DNS çözümlemesi burada yapılmaz; yalnızca literal kontrol edilir.
    private static boolean isLocalOrPrivateIp(String host) {
        if (host == null) {
            return true;
        }
        if ("localhost".equals(host) || host.endsWith(".localhost")) {
            return true;
        }

        boolean ipv4 = host.matches("^\\d{1,3}(\\.\\d{1,3}){3}$");
        boolean ipv6 = host.contains(":");
        if (!ipv4 && !ipv6) {
            return false;
        }

        try {
            java.net.InetAddress addr = java.net.InetAddress.getByName(host);
            return addr.isAnyLocalAddress() || addr.isLoopbackAddress()
                    || addr.isLinkLocalAddress() || addr.isSiteLocalAddress();
        } catch (java.net.UnknownHostException e) {
            return true;
        }
    }

    // Alan adını çözümler; çözümlenen TÜM adresler genel (public) olmalı.
    // Özel/yerel/loopback/link-local/multicast adres varsa false döner.
    // DNS hatası da false (fail-closed). Not: DNS yeniden bağlama (rebinding)
    // riski tamamen ortadan kalkmaz; bu kontrol bir azaltmadır.
    static boolean resolvesToPublicAddresses(String url) {
        if (url == null) {
            return false;
        }
        try {
            String host = URI.create(url.trim()).getHost();
            if (host == null) {
                return false;
            }
            if (isLocalOrPrivateIp(host)) {
                return false;
            }
            java.net.InetAddress[] adresler =
                    java.net.InetAddress.getAllByName(host);
            if (adresler.length == 0) {
                return false;
            }
            for (java.net.InetAddress addr : adresler) {
                if (addr.isAnyLocalAddress() || addr.isLoopbackAddress()
                        || addr.isLinkLocalAddress() || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Trendyol ürün sayfaları query/fragment olmadan da çalışır; takip
    // parametreleri (boutiqueId, merchantId vb.) kaldırılır. Diğer mağazalar
    // için URL'ye dokunulmaz. Dönen URL her zaman belongsTo ile doğrulanır.
    static String normalizeProductUrl(String url, String domain) {
        if (url == null || domain == null) {
            return null;
        }
        if (!"trendyol.com".equals(domain)) {
            return url;
        }
        try {
            URI uri = URI.create(url.trim());
            String candidate = url.trim();
            if (uri.getRawQuery() != null || uri.getRawFragment() != null) {
                URI clean = new URI(
                        uri.getScheme(),
                        uri.getUserInfo(),
                        uri.getHost(),
                        uri.getPort(),
                        uri.getPath(),
                        null,
                        null);
                candidate = clean.toString();
            }
            return belongsTo(candidate, domain) ? candidate : null;
        } catch (Exception e) {
            return null;
        }
    }
}
