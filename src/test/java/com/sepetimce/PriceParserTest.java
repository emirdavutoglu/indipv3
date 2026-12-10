package com.sepetimce;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriceParserTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1299.90|1299.9",
            "1.299,90|1299.9",
            "1,299.90|1299.9",
            "1.299|1299.0",
            "42.999|42999.0",
            "1.299 TL|1299.0",
            "1.234.567|1234567.0",
            "₺1.299,90|1299.9",
            "1299,5|1299.5",
            "1.299\u00A0TL|1299.0"
    })
    void fiyatiDogruOkur(String metin, double beklenen) {
        assertEquals(beklenen, PriceParser.parse(metin).orElseThrow(), 0.001);
    }

    @Test
    void gecersizMetniReddeder() {
        for (String metin : new String[]{null, "", "yok", "0", "-5"}) {
            assertTrue(PriceParser.parse(metin).isEmpty());
        }
    }
}
