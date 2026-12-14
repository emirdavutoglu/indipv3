package com.sepetimce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Hedef fiyat semantiği: null = değişmez, <=0 = temizle, >0 = ayarla.
class FavoriteControllerTest {

    private FavoriteRepository repository;
    private FavoriteController controller;

    @BeforeEach
    void setUp() {
        repository = mock(FavoriteRepository.class);
        controller = new FavoriteController(repository);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private FavoriteController.FavoriteRequest istek(Double hedef) {
        return new FavoriteController.FavoriteRequest("cihaz-1", 5L, hedef);
    }

    @Test
    void yeniFavoriyeHedefAyarlenir() {
        when(repository.findByOwnerKeyAndProductId("cihaz-1", 5L))
                .thenReturn(Optional.empty());

        var yanit = controller.add(istek(250.0));

        assertEquals(250.0, yanit.targetPrice());
    }

    @Test
    void hedefsizIstekHedefiBozmaz() {
        Favorite mevcut = new Favorite("cihaz-1", 5L);
        mevcut.setTargetPrice(300.0);
        when(repository.findByOwnerKeyAndProductId("cihaz-1", 5L))
                .thenReturn(Optional.of(mevcut));

        var yanit = controller.add(istek(null));

        assertEquals(300.0, yanit.targetPrice());
    }

    @Test
    void sifirHedefiTemizler() {
        Favorite mevcut = new Favorite("cihaz-1", 5L);
        mevcut.setTargetPrice(300.0);
        when(repository.findByOwnerKeyAndProductId("cihaz-1", 5L))
                .thenReturn(Optional.of(mevcut));

        var yanit = controller.add(istek(0.0));

        assertNull(yanit.targetPrice());
    }

    @Test
    void mevcutHedefGuncellenir() {
        Favorite mevcut = new Favorite("cihaz-1", 5L);
        mevcut.setTargetPrice(300.0);
        when(repository.findByOwnerKeyAndProductId("cihaz-1", 5L))
                .thenReturn(Optional.of(mevcut));

        var yanit = controller.add(istek(199.9));

        assertEquals(199.9, yanit.targetPrice());
    }
}
