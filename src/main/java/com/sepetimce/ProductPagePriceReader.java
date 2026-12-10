package com.sepetimce;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.util.Optional

@Component
public class ProductPagePriceReader {

    public Optional<Double> readPrice(ProductOffer offer) {

        if (offer == null || offer.getProductUrl() == null
                || offer.getProductUrl().isBlank()) {
            return Optional.empty();
        }

        String url = offer.getProductUrl();

        if (!StoreUrls.belongsTo(url, offer.getStore().getDomain())) {
            return Optional.empty();
        }

        try {
            Connection.Response response = Jsoup.connect(url)
                    .userAgent("Indip/1.0 (fiyat takibi)")
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                    .header("Accept-Language", "tr-TR,tr;q=0.9,en-US;q=0.8")
                    .timeout(20000)
                    .followRedirects(true)
                    .ignoreHttpErrors(true)
                    .execute();

            System.out.println("HTTP DURUMU: " + response.statusCode());
            System.out.println("SON URL: " + response.url());

            if (response.statusCode() == 403) {
                throw new IllegalStateException("HTTP 403 - Mağaza erişimi reddetti.");
            }

            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        "HTTP " + response.statusCode() + " - Sayfa açılamadı."
                );
            }

            Document document = Jsoup.parse(
                    response.body(),
                    response.url().toString()
            );

            Optional<Double> jsonLdPrice = findJsonLdPrice(document);

            if (jsonLdPrice.isPresent()) {
                return jsonLdPrice;
            }

            Optional<Double> metaPrice = findMetaPrice(document);

            if (metaPrice.isPresent()) {
                return metaPrice;
            }

            System.out.println("Sayfada fiyat bilgisi bulunamadı: " + url);

            return Optional.empty();

        } catch (Exception e) {

            System.out.println("Fiyat okuma hatası: " + e.getMessage());

            throw new IllegalStateException(
                    "Sayfa okunamadı: " + e.getMessage(), e
            );
        }
    }

    private Optional<Double> findJsonLdPrice(Document document) {

        for (Element script : document.select(
                "script[type=application/ld+json]")) {

            String json = script.data();

            if (json == null || json.isBlank()) {
                json = script.html();
            }

            Optional<Double> price = findPriceInJson(json);

            if (price.isPresent()) {
                return price;
            }
        }

        return Optional.empty();
    }

    private Optional<Double> findPriceInJson(String json) {

        if (json == null || json.isBlank()) {
            return Optional.empty();
        }

        try {
            tools.jackson.databind.JsonNode root =
                    new tools.jackson.databind.ObjectMapper().readTree(json);

            return searchJsonNode(root);

        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private Optional<Double> searchJsonNode(
            tools.jackson.databind.JsonNode node) {

        if (node == null) {
            return Optional.empty();
        }

        if (node.isArray()) {
            for (tools.jackson.databind.JsonNode child : node) {
                Optional<Double> result = searchJsonNode(child);

                if (result.isPresent()) {
                    return result;
                }
            }
        }

        if (node.isObject()) {

            tools.jackson.databind.JsonNode typeNode = node.get("@type");

            boolean isProductOrOffer = typeNode != null &&
                    (typeNode.asText().equalsIgnoreCase("Product")
                            || typeNode.asText().equalsIgnoreCase("Offer")
                            || typeNode.asText().equalsIgnoreCase("AggregateOffer"));

            if (isProductOrOffer) {

                tools.jackson.databind.JsonNode offers = node.get("offers");

                if (offers != null) {
                    Optional<Double> price = searchJsonNode(offers);

                    if (price.isPresent()) {
                        return price;
                    }
                }

                Optional<Double> directPrice = readPriceValue(node.get("price"));

                if (directPrice.isPresent()) {
                    return directPrice;
                }

                Optional<Double> lowPrice = readPriceValue(node.get("lowPrice"));

                if (lowPrice.isPresent()) {
                    return lowPrice;
                }
            }

            for (var field : node.properties()) {

                Optional<Double> result = searchJsonNode(field.getValue());

                if (result.isPresent()) {
                    return result;
                }
            }
        }

        return Optional.empty();
    }

    private Optional<Double> readPriceValue(
            tools.jackson.databind.JsonNode node) {

        if (node == null || node.isNull()) {
            return Optional.empty();
        }

        // JSON'daki gerçek sayı zaten belirsiz değildir, metin gibi yorumlama
        if (node.isNumber()) {
            double price = node.doubleValue();
            return price > 0 ? Optional.of(price) : Optional.empty();
        }

        return PriceParser.parse(node.asText());
    }

    private Optional<Double> findMetaPrice(Document document) {

        String[] selectors = {
                "meta[property=product:price:amount]",
                "meta[property=og:price:amount]",
                "meta[itemprop=price]",
                "meta[name=price]"
        };

        for (String selector : selectors) {

            Element element = document.selectFirst(selector);

            if (element != null) {

                String value = element.hasAttr("content")
                        ? element.attr("content")
                        : element.text();

                Optional<Double> price = PriceParser.parse(value);

                if (price.isPresent()) {
                    return price;
                }
            }
        }

        Element itemPrice = document.selectFirst("[itemprop=price]");

        if (itemPrice != null) {

            String value = itemPrice.hasAttr("content")
                    ? itemPrice.attr("content")
                    : itemPrice.text();

            return PriceParser.parse(value);
        }

        return Optional.empty();
    }
}
