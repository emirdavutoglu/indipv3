package com.sepetimce;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class NetgsmSmsService {

    @Value("${netgsm.api-key:}")
    private String apiKey;

    @Value("${netgsm.sender:}")
    private String sender;

    private final RestClient client = RestClient.create();

    public void sendPriceAlertSms(
            String phoneNumber,
            ProductOffer offer,
            double targetPrice) {

        if (apiKey.isBlank() || sender.isBlank()) {
            System.out.println("Netgsm ayarları yapılmadığı için SMS gönderilmedi.");
            return;
        }

        String phone = normalizePhone(phoneNumber);

        String message = offer.getProduct().getName()
                + " icin belirlediginiz hedef fiyat olan "
                + targetPrice
                + " TL seviyesine ulasildi. Indip.";

        Map<?, ?> tokenResponse = client.post()
                .uri("https://ext-api.netgsm.com.tr/auth/v3/token/refresh")
                .body(Map.of("refresh_token", apiKey))
                .retrieve()
                .body(Map.class);

        if (tokenResponse == null || tokenResponse.get("access_token") == null) {
            throw new RuntimeException("Netgsm token alınamadı.");
        }

        String token = tokenResponse.get("access_token").toString();

        Map<String, Object> smsBody = Map.of(
                "sender", sender,
                "encoding", "TURKISH",
                "iysFilter", "NONE",
                "messages", List.of(
                        Map.of(
                                "recipient", phone,
                                "text", message
                        )
                )
        );

        client.post()
                .uri("https://ext-api.netgsm.com.tr/sms/v3/send")
                .header("Authorization", "Bearer " + token)
                .body(smsBody)
                .retrieve()
                .toBodilessEntity();

        System.out.println("SMS gönderim isteği Netgsm'e iletildi: " + phone);
    }

    private String normalizePhone(String phoneNumber) {
        String digits = phoneNumber.replaceAll("\\D", "");

        if (digits.matches("05\\d{9}")) {
            digits = "90" + digits.substring(1);
        } else if (digits.matches("5\\d{9}")) {
            digits = "90" + digits;
        }

        if (!digits.matches("905\\d{9}")) {
            throw new IllegalArgumentException(
                    "Telefon numarası 05XXXXXXXXX biçiminde olmalı."
            );
        }

        return "+" + digits;
    }
}
