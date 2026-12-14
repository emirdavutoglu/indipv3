package com.sepetimce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Telefon doğrulama ve rate limit: veritabanı gerektirmez.
class PriceAlertServiceTest {

    private PriceAlertRepository alertRepository;
    private ProductOfferRepository offerRepository;
    private AppNotificationService notificationService;
    private PriceAlertService service;

    private ProductOffer offer;

    @BeforeEach
    void setUp() {
        alertRepository = mock(PriceAlertRepository.class);
        offerRepository = mock(ProductOfferRepository.class);
        notificationService = mock(AppNotificationService.class);
        service = new PriceAlertService(
                alertRepository, offerRepository, notificationService);

        Product product = new Product("Test Ürün", 100, "Test", 1, "img");
        Store store = new Store("Mağaza", "https://magaza.com");
        offer = new ProductOffer(100, "https://magaza.com/urun", product, store);
        ReflectionTestUtils.setField(offer, "id", 1L);

        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(alertRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void gecersizTelefonReddedilir() {
        for (String telefon : new String[]{
                "12345", "0532123456", "053212345678",
                "+905321234567", "0532 123 45 67", "abc"}) {
            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> service.createAlert(1L, 90, telefon));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
        verify(alertRepository, never()).save(any());
    }

    @Test
    void bosTelefonReddedilir() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.createAlert(1L, 90, "   "));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void gecerliTelefonKaydedilir() {
        PriceAlert alert = service.createAlert(1L, 90, "05321234567");
        assertEquals("05321234567", alert.getPhoneNumber());
        verify(alertRepository).save(any(PriceAlert.class));
    }

    @Test
    void telefonBasiSaatlikKotaAsilamaz() {
        for (int i = 0; i < 10; i++) {
            service.createAlert(1L, 90, "05321234567");
        }

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.createAlert(1L, 90, "05321234567"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex.getStatusCode());
        verify(alertRepository, times(10)).save(any());
    }

    @Test
    void farkliTelefonlarAyriKotaSayilir() {
        for (int i = 0; i < 10; i++) {
            service.createAlert(1L, 90, "05321234567");
        }
        // Farklı numara kendi kotasından yararlanır
        service.createAlert(1L, 90, "05439876543");
        verify(alertRepository, times(11)).save(any());
    }
}
