package com.sepetimce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// StoreController.addStore websiteUrl doğrulaması.
class StoreControllerTest {

    private StoreRepository storeRepository;
    private ProductOfferRepository offerRepository;
    private StoreController controller;

    @BeforeEach
    void setUp() {
        storeRepository = mock(StoreRepository.class);
        offerRepository = mock(ProductOfferRepository.class);
        controller = new StoreController(storeRepository, offerRepository);
        when(storeRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void gecersizWebsiteUrlReddedilir() {
        String[] gecersiz = {
                null, "", "   ",
                "ftp://magaza.com", "javascript:alert(1)",
                "magaza.com", "http://", "https://"
        };
        for (String url : gecersiz) {
            Store store = new Store("Mağaza", url);
            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> controller.addStore(store));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
        verify(storeRepository, never()).save(any());
    }

    @Test
    void gecerliWebsiteUrlKabulEdilir() {
        Store store = new Store("Mağaza", "https://www.trendyol.com");
        Store sonuc = controller.addStore(store);
        verify(storeRepository).save(store);
        assertEquals("https://www.trendyol.com", sonuc.getWebsiteUrl());
    }
}
