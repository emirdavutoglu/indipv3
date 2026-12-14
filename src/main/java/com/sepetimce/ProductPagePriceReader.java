package com.sepetimce;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.UnsupportedMimeTypeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Ürün sayfasından fiyat okur.
 *
 * Kurallar:
 * - JSON-LD öncelikli; meta etiketler yedek.
 * - AggregateOffer.lowPrice asla gerçek fiyat sayılmaz.
 * - Yalnızca TRY/TL/₺ para birimi kabul edilir.
 * - JSON-LD ürün adı takip edilen ürünle eşleşmelidir.
 * - Makul aralık ve önceki fiyata göre değişim kontrolü uygulanır.
 * - Her ret nedeni PriceCheckStatus ile ayrı raporlanır.
 */
@Component
public class ProductPagePriceReader {

    private static final Logger log =
            LoggerFactory.getLogger(ProductPagePriceReader.class);

    private static final String SOURCE_JSON_LD = "JSON-LD";
    private static final String SOURCE_META = "META";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${indip.price.accepted-currencies:TRY,TL,₺}")
    private String acceptedCurrenciesRaw;

    @Value("${indip.price.require-currency:true}")
    private boolean requireCurrency;

    @Value("${indip.price.min:1}")
    private double minPrice;

    @Value("${indip.price.max:10000000}")
    private double maxPrice;

    // Yeni fiyat, önceki fiyatın bu katından fazla saparsa şüpheli sayılır
    @Value("${indip.price.max-deviation-factor:20}")
    private double maxDeviationFactor;

    private Set<String> acceptedCurrencies() {
        return Set.of(acceptedCurrenciesRaw.split(","));
    }

    public PriceFetchResult readPrice(ProductOffer offer) {

        if (offer == null || offer.getProductUrl() == null
                || offer.getProductUrl().isBlank()) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.NOT_FOUND, "Ürün URL'si tanımlı değil.");
        }

        String url = offer.getProductUrl();
        String domain = offer.getStore().getDomain();
        String fetchUrl = StoreUrls.normalizeProductUrl(url, domain);

        if (fetchUrl == null || !StoreUrls.belongsTo(fetchUrl, domain)) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.NOT_FOUND,
                    "URL mağaza alan adıyla eşleşmiyor: " + url);
        }

        Document document;
        try {
            document = fetchDocument(fetchUrl, domain);
        } catch (Exception e) {
            return classifyFetchError(e, fetchUrl);
        }

        if (document == null) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.HTML_ERROR, "Sayfa ayrıştırılamadı.");
        }

        // 1) JSON-LD adayları topla ve filtrele
        List<PriceCandidate> candidates = collectJsonLdCandidates(document);
        log.debug("{} JSON-LD aday sayısı: {}", fetchUrl, candidates.size());

        String trackedName = offer.getProduct() != null
                ? offer.getProduct().getName() : null;

        List<PriceCandidate> matched = new ArrayList<>();
        boolean sawCurrencyReject = false;
        boolean sawMismatch = false;

        for (PriceCandidate c : candidates) {
            if (!isCurrencyAccepted(c.currency())) {
                sawCurrencyReject = true;
                log.debug("Para birimi reddedildi: {} ({})", c.currency(), fetchUrl);
                continue;
            }
            if (!nameMatches(trackedName, c.name())) {
                sawMismatch = true;
                log.debug("Ürün adı eşleşmedi: '{}' vs '{}' ({})",
                        c.name(), trackedName, fetchUrl);
                continue;
            }
            matched.add(c);
        }

        if (!matched.isEmpty()) {
            // Birden fazla farklı fiyat adayı varsa hangisinin doğru
            // olduğu belirsizdir; varyant karışmasını önlemek için reddet.
            double first = matched.get(0).price();
            boolean ambiguous = matched.stream()
                    .anyMatch(c -> Math.abs(c.price() - first) > 0.01);

            if (ambiguous) {
                return PriceFetchResult.failure(
                        PriceCheckStatus.PRODUCT_MISMATCH,
                        "Sayfada birden fazla farklı fiyat adayı var.");
            }

            return validateAndReturn(
                    matched.get(0).price(), fetchUrl, SOURCE_JSON_LD, offer);
        }

        // 2) Meta etiket yedeği
        Optional<Double> metaPrice = findMetaPrice(document);
        if (metaPrice.isPresent()) {
            return validateAndReturn(
                    metaPrice.get(), fetchUrl, SOURCE_META, offer);
        }

        // 3) Hiçbir kaynakta fiyat yok
        if (sawCurrencyReject) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.CURRENCY_UNVERIFIED,
                    "Fiyat bulundu ancak para birimi TRY/TL doğrulanamadı.");
        }
        if (sawMismatch) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.PRODUCT_MISMATCH,
                    "Sayfadaki ürün takip edilen ürünle eşleşmedi.");
        }
        return PriceFetchResult.failure(
                PriceCheckStatus.NOT_FOUND, "Sayfada fiyat bilgisi yok.");
    }

    // ---------- HTTP ----------

    private Connection newConnection(String url) {
        return Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (compatible; IndipBot/1.0; +https://indip.local)")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                .timeout(20000)
                .followRedirects(false)
                .maxBodySize(5_000_000)
                .ignoreHttpErrors(true);
    }

    // Yönlendirmeler otomatik takip edilmez; her hedef StoreUrls ile
    // yeniden doğrulanır. İç IP/localhost'a giden yönlendirmeler reddedilir.
    private Document fetchDocument(String url, String domain) throws Exception {
        String current = url;

        for (int redirect = 0; redirect <= 3; redirect++) {
            // DNS rebinding azaltımı: hedef adres genel IP'lere çözülmeli
            if (!StoreUrls.resolvesToPublicAddresses(current)) {
                throw new HttpStatusFailure(0);
            }

            Connection.Response response;
            try {
                response = newConnection(current).execute();
            } catch (UnsupportedMimeTypeException e) {
                response = newConnection(current).ignoreContentType(true).execute();
            }

            int status = response.statusCode();
            log.debug("HTTP {} - {}", status, response.url());

            if (status >= 300 && status < 400) {
                String location = response.header("Location");
                if (location == null || location.isBlank()) {
                    throw new HttpStatusFailure(status);
                }
                current = URI.create(current).resolve(location).toString();
                if (!StoreUrls.belongsTo(current, domain)) {
                    throw new HttpStatusFailure(0);
                }
                continue;
            }

            if (status == 403) {
                throw new HttpStatusFailure(403);
            }
            if (status == 404) {
                throw new HttpStatusFailure(404);
            }
            if (status != 200) {
                throw new HttpStatusFailure(status);
            }

            return Jsoup.parse(response.body(), response.url().toString());
        }

        throw new HttpStatusFailure(0);
    }

    private PriceFetchResult classifyFetchError(Exception e, String url) {
        if (e instanceof HttpStatusFailure http) {
            if (http.status == 0) {
                return PriceFetchResult.failure(
                        PriceCheckStatus.HTML_ERROR,
                        "Güvenlik: yönlendirme reddedildi veya çok fazla yönlendirme.");
            }
            if (http.status == 403) {
                return PriceFetchResult.failure(
                        PriceCheckStatus.BLOCKED_403,
                        "Mağaza erişimi reddetti (HTTP 403).");
            }
            if (http.status == 404) {
                return PriceFetchResult.failure(
                        PriceCheckStatus.NOT_FOUND_404,
                        "Ürün sayfası bulunamadı (HTTP 404).");
            }
            return PriceFetchResult.failure(
                    PriceCheckStatus.HTML_ERROR,
                    "HTTP " + http.status + " döndü.");
        }
        if (e instanceof SocketTimeoutException
                || e.getClass().getName().toLowerCase(Locale.ROOT)
                        .contains("timeout")) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.TIMEOUT, "Bağlantı zaman aşımı.");
        }
        log.warn("Sayfa okunamadı: {} - {}", url, e.getMessage());
        return PriceFetchResult.failure(
                PriceCheckStatus.HTML_ERROR,
                "Sayfa okunamadı: " + e.getMessage());
    }

    private static final class HttpStatusFailure extends Exception {
        final int status;
        HttpStatusFailure(int status) { this.status = status; }
    }

    // ---------- JSON-LD ----------

    private record PriceCandidate(double price, String currency,
                                  String name, String kind) {}

    private List<PriceCandidate> collectJsonLdCandidates(Document document) {
        List<PriceCandidate> candidates = new ArrayList<>();

        for (Element script : document.select(
                "script[type=application/ld+json]")) {

            String json = script.data();
            if (json == null || json.isBlank()) {
                json = script.html();
            }
            if (json == null || json.isBlank()) {
                continue;
            }

            try {
                JsonNode root = objectMapper.readTree(json);
                collectFromNode(root, candidates);
            } catch (Exception e) {
                log.debug("JSON-LD ayrıştırılamadı: {}", e.getMessage());
            }
        }
        return candidates;
    }

    private void collectFromNode(JsonNode node,
                                 List<PriceCandidate> out) {
        if (node == null) return;

        if (node.isArray()) {
            for (JsonNode child : node) {
                collectFromNode(child, out);
            }
            return;
        }

        if (!node.isObject()) return;

        String type = typeOf(node);

        if ("Product".equalsIgnoreCase(type)) {
            String name = textOf(node.get("name"));
            JsonNode offers = node.get("offers");
            if (offers != null) {
                collectFromOffers(offers, name, out);
            }
            // offers dışındaki alanlarda başka Product/Offer
            // aramaya devam et (önerilen ürünler de Product tipindedir;
            // isim eşleşmesi bunları zaten eler)
            for (var field : node.properties()) {
                if (!"offers".equals(field.getKey())) {
                    collectFromNode(field.getValue(), out);
                }
            }
            return;
        }

        if ("Offer".equalsIgnoreCase(type)) {
            addOfferCandidate(node, null, out);
        } else if ("AggregateOffer".equalsIgnoreCase(type)) {
            addAggregateCandidate(node, null, out);
        }

        // İç içe yapılar (@graph, itemListElement vb.) için tüm alanları gez
        for (var field : node.properties()) {
            collectFromNode(field.getValue(), out);
        }
    }

    private void collectFromOffers(JsonNode offers, String productName,
                                   List<PriceCandidate> out) {
        if (offers == null) return;

        if (offers.isArray()) {
            for (JsonNode item : offers) {
                collectFromOffers(item, productName, out);
            }
            return;
        }

        if (!offers.isObject()) return;

        String type = typeOf(offers);
        if ("Offer".equalsIgnoreCase(type)) {
            addOfferCandidate(offers, productName, out);
        } else if ("AggregateOffer".equalsIgnoreCase(type)) {
            addAggregateCandidate(offers, productName, out);
        } else {
            // Tekrarsız iç içe offers yapısı
            collectFromNode(offers, out);
        }
    }

    private void addOfferCandidate(JsonNode offer, String productName,
                                   List<PriceCandidate> out) {
        Double price = priceValue(offer.get("price"));
        if (price == null) return;

        out.add(new PriceCandidate(
                price,
                textOf(offer.get("priceCurrency")),
                productName,
                "OFFER"));
    }

    private void addAggregateCandidate(JsonNode aggregate, String productName,
                                       List<PriceCandidate> out) {
        // lowPrice/highPrice ASLA gerçek satış fiyatı sayılmaz.
        // Yalnızca tek bir Offer içeriyorsa o fiyat kullanılabilir.
        JsonNode inner = aggregate.get("offers");
        if (inner == null) return;

        if (inner.isArray()) {
            if (inner.size() == 1) {
                JsonNode only = inner.get(0);
                if (only.isObject()
                        && "Offer".equalsIgnoreCase(typeOf(only))) {
                    addOfferCandidate(only, productName, out);
                }
            }
            // Birden fazla satıcı teklifi: hangisinin bizim ürün
            // olduğu belirsiz, fiyat alınmaz.
            return;
        }

        if (inner.isObject()
                && "Offer".equalsIgnoreCase(typeOf(inner))) {
            addOfferCandidate(inner, productName, out);
        }
    }

    private String typeOf(JsonNode node) {
        JsonNode typeNode = node.get("@type");
        if (typeNode == null) return null;
        if (typeNode.isArray() && !typeNode.isEmpty()) {
            return typeNode.get(0).asText(null);
        }
        return typeNode.asText(null);
    }

    private String textOf(JsonNode node) {
        if (node == null || node.isNull()) return null;
        String text = node.asText(null);
        return (text == null || text.isBlank()) ? null : text.trim();
    }

    private Double priceValue(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isNumber()) {
            double v = node.doubleValue();
            return v > 0 ? v : null;
        }
        if (node.isTextual()) {
            return PriceParser.parse(node.asText()).orElse(null);
        }
        return null;
    }

    // ---------- Meta etiketler ----------

    private Optional<Double> findMetaPrice(Document document) {

        String[] amountSelectors = {
                "meta[property=product:price:amount]",
                "meta[property=og:price:amount]",
                "meta[itemprop=price]",
                "meta[name=price]"
        };

        for (String selector : amountSelectors) {
            Element element = document.selectFirst(selector);
            if (element == null) continue;

            String value = element.hasAttr("content")
                    ? element.attr("content") : element.text();
            Optional<Double> price = PriceParser.parse(value);
            if (price.isEmpty()) continue;

            // Para birimi meta'sı varsa doğrula
            String currency = metaCurrency(document);
            if (currency != null && !isCurrencyAccepted(currency)) {
                log.debug("Meta para birimi reddedildi: {}", currency);
                return Optional.empty();
            }
            if (requireCurrency && currency == null) {
                log.debug("Meta para birimi yok; fiyat reddedildi.");
                return Optional.empty();
            }
            return price;
        }

        Element itemPrice = document.selectFirst("[itemprop=price]");
        if (itemPrice != null) {
            String value = itemPrice.hasAttr("content")
                    ? itemPrice.attr("content") : itemPrice.text();
            Optional<Double> price = PriceParser.parse(value);
            if (price.isPresent()) {
                String currency = metaCurrency(document);
                if (currency != null && !isCurrencyAccepted(currency)) {
                    return Optional.empty();
                }
                if (requireCurrency && currency == null) {
                    return Optional.empty();
                }
                return price;
            }
        }

        return Optional.empty();
    }

    private String metaCurrency(Document document) {
        String[] selectors = {
                "meta[property=product:price:currency]",
                "meta[property=og:price:currency]",
                "meta[itemprop=priceCurrency]"
        };
        for (String selector : selectors) {
            Element el = document.selectFirst(selector);
            if (el != null && el.hasAttr("content")) {
                return el.attr("content").trim();
            }
        }
        return null;
    }

    // ---------- Doğrulama ----------

    private boolean isCurrencyAccepted(String currency) {
        if (currency == null || currency.isBlank()) {
            return !requireCurrency;
        }
        String normalized = currency.trim().toUpperCase(Locale.ROOT);
        return acceptedCurrencies().contains(normalized)
                || acceptedCurrencies().contains(currency.trim());
    }

    private boolean nameMatches(String tracked, String candidate) {
        // Aday isim yoksa (bağımsız Offer) isim kontrolü uygulanamaz;
        // tek aday durumunda kabul edilir.
        if (candidate == null || candidate.isBlank()) return true;
        if (tracked == null || tracked.isBlank()) return true;

        String a = normalizeName(tracked);
        String b = normalizeName(candidate);
        if (a.isEmpty() || b.isEmpty()) return true;

        return a.equals(b) || a.contains(b) || b.contains(a);
    }

    private String normalizeName(String name) {
        return name.toLowerCase(Locale.forLanguageTag("tr"))
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private PriceFetchResult validateAndReturn(
            double price, String url, String source, ProductOffer offer) {

        if (!Double.isFinite(price) || price < minPrice
                || price > maxPrice) {
            return PriceFetchResult.failure(
                    PriceCheckStatus.SUSPICIOUS_PRICE,
                    "Fiyat makul aralığın dışında: " + price);
        }

        double previous = offer.getPrice();
        if (previous > 0 && maxDeviationFactor > 0) {
            if (price > previous * maxDeviationFactor
                    || price < previous / maxDeviationFactor) {
                return PriceFetchResult.failure(
                        PriceCheckStatus.SUSPICIOUS_PRICE,
                        "Fiyat önceki değere göre aşırı farklı: "
                                + previous + " -> " + price);
            }
        }

        log.info("Fiyat okundu [{}]: {} = {} TL ({})",
                source, offer.getProduct().getName(), price, url);

        return PriceFetchResult.success(price, url, source);
    }
}
