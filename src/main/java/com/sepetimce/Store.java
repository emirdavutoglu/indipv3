package com.sepetimce;

import jakarta.persistence.*;
import java.net.URI;
import java.util.Locale;

@Entity
@Table(name = "stores")
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String websiteUrl;

    public Store() {
    }

    public Store(String name, String websiteUrl) {
        this.name = name;
        this.websiteUrl = websiteUrl;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getWebsiteUrl() {
        return websiteUrl;
    }

    public String getDomain() {
        if (websiteUrl == null || websiteUrl.isBlank()) {
            return null;
        }

        try {
            String url = websiteUrl.trim();

            if (!url.matches("(?i)^https?://.*")) {
                url = "https://" + url;
            }

            String host = URI.create(url).getHost();

            if (host == null) {
                return null;
            }

            host = host.toLowerCase(Locale.ROOT);

            if (host.startsWith("www.")) {
                host = host.substring(4);
            }

            while (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }

            return host;

        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
