package com.sepetimce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Veritabanı gerektirmez; repository mock'lanır.
class PriceHistoryServiceTest {

    private PriceHistoryRepository repository;
    private PriceHistoryService service;

    @BeforeEach
    void setUp() {
        repository = mock(PriceHistoryRepository.class);
        service = new PriceHistoryService(repository);
    }

    private ProductOffer offer(double price, String status) {
        ProductOffer offer = new ProductOffer(price, "https://ornek.com/urun", null, null);
        offer.setLastCheckStatus(status);
        ReflectionTestUtils.setField(offer, "id", 1L);
        return offer;
    }

    private PriceHistory history(double price, ProductOffer offer,
                                  LocalDateTime recordedAt) {
        PriceHistory h = new PriceHistory(price, offer);
        ReflectionTestUtils.setField(h, "recordedAt", recordedAt);
        return h;
    }

    @Test
    void gecmisYoksaKaydedilir() {
        ProductOffer offer = offer(100.0, "SUCCESS");
        when(repository.findFirstByOffer_IdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        PriceHistory result = service.recordPrice(offer);

        verify(repository).save(any(PriceHistory.class));
        assertEquals(100.0, result.getPrice());
    }

    @Test
    void ayniDogrulanmisFiyatTekrarKaydedilmez() {
        ProductOffer offer = offer(100.0, "SUCCESS");
        PriceHistory son = history(100.0, offer, LocalDateTime.now());
        when(repository.findFirstByOffer_IdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.of(son));

        PriceHistory result = service.recordPrice(offer);

        verify(repository, never()).save(any());
        assertSame(son, result);
    }

    @Test
    void farkliFiyatKaydedilir() {
        ProductOffer offer = offer(90.0, "SUCCESS");
        PriceHistory son = history(100.0, offer, LocalDateTime.now());
        when(repository.findFirstByOffer_IdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.of(son));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        PriceHistory result = service.recordPrice(offer);

        verify(repository).save(any(PriceHistory.class));
        assertEquals(90.0, result.getPrice());
    }

    @Test
    void dogrulanmamisAyniFiyatBirSaatIcindeTekrarKaydedilmez() {
        // Son kayıt doğrulanmamış (verified=false) ve 1 saat içinde;
        // teklif SUCCESS olsa bile gereksiz tekrar yazılmaz.
        ProductOffer oncekiTeklif = offer(100.0, "NOT_CHECKED");
        ProductOffer offer = offer(100.0, "SUCCESS");
        PriceHistory son = history(100.0, oncekiTeklif, LocalDateTime.now());
        when(repository.findFirstByOffer_IdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.of(son));

        PriceHistory result = service.recordPrice(offer);

        verify(repository, never()).save(any());
        assertSame(son, result);
    }

    @Test
    void dogrulanmamisEskiKayitYeniDogrulanmisKayitYazdirir() {
        // Son doğrulanmamış kayıt 1 saatten eskiyse yeni SUCCESS kaydı yazılır.
        ProductOffer oncekiTeklif = offer(100.0, "NOT_CHECKED");
        ProductOffer offer = offer(100.0, "SUCCESS");
        PriceHistory son = history(100.0, oncekiTeklif,
                LocalDateTime.now().minusHours(2));
        when(repository.findFirstByOffer_IdOrderByRecordedAtDesc(1L))
                .thenReturn(Optional.of(son));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        PriceHistory result = service.recordPrice(offer);

        verify(repository).save(any(PriceHistory.class));
        assertEquals(true, result.isVerified());
    }
}
