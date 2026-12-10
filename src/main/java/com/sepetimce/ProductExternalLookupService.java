package com.sepetimce;

import org.jsoup.Jsoup;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductExternalLookupService {

    private final ObjectMapper objectMapper;

    public ProductExternalLookupService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Optional<ExternalProduct> findByBarcode(String barcode) {

        if (barcode == null || !barcode.matches("\\d{8,14}")) {
            throw new IllegalArgumentException("Geçersiz barkod");
        }

        List<String> sources = List.of(
                "https://world.openproductsfacts.org/api/v2/product/"
                        + barcode + ".json",
                "https://world.openfoodfacts.org/api/v2/product/"
                        + barcode + ".json"
        );

        for (String url : sources) {
            try {
                String response = Jsoup.connect(url)
                        .ignoreContentType(true)
                        .userAgent("Indip/1.0 (product lookup)")
                        .timeout(10000)
                        .get()
                        .text();

                JsonNode root = objectMapper.readTree(response);

                if (root.path("status").asInt() != 1) {
                    continue;
                }

                JsonNode product = root.path("product");

                String name = firstNonBlank(
                        product.path("product_name").asText(""),
                        product.path("product_name_tr").asText(""),
                        product.path("product_name_en").asText(),
                        product.path("generic_name").asText()
                );

                if (name.isBlank()) {
                    continue;
                }

                String image = firstNonBlank(
                        product.path("image_front_url").asText(""),
                        product.path("image_url").asText()
                );

                String brand = product.path("brands").asText("");

                return Optional.of(new ExternalProduct(
                        barcode,
                        name,
                        brand,
                        image,
                        url.contains("openproductsfacts")
                                ? "Open Products Facts"
                                : "Open Food Facts"
                ));

            } catch (Exception e) {
                System.err.println(
                        "Ürün kaynağına erişilemedi: " + e.getMessage());
            }
        }

        return Optional.empty();
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }

    public record ExternalProduct(
            String barcode,
            String name,
            String brand,
            String imageUrl,
            String source
    ) {}
}
