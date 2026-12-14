package io.github.bellybelly21.urlshortener.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Base62EncoderTest {

    private final Base62Encoder encoder = new Base62Encoder();

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "61, Z", "62, 10", "125, 21"})
    void shouldEncodeIdsCorrectly(long id, String expected) {
        assertEquals(expected, encoder.encode(id));
    }

    @Test
    void shouldThrowExceptionForNegativeId() {
        assertThrows(IllegalArgumentException.class, () -> encoder.encode(-1L));
    }
}