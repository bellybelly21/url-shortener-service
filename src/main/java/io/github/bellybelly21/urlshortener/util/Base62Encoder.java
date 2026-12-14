package io.github.bellybelly21.urlshortener.util;

import org.springframework.stereotype.Component;

@Component
public class Base62Encoder {

    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length(); // 62

    public String encode(long id) {
        if (id < 0) {
            throw new IllegalArgumentException("El ID no puede ser negativo");
        }
        if (id == 0) {
            return String.valueOf(ALPHABET.charAt(0));
        }

        StringBuilder encoded = new StringBuilder();
        long current = id;
        while (current > 0) {
            int remainder = (int) (current % BASE);
            encoded.append(ALPHABET.charAt(remainder));
            current /= BASE;
        }
        return encoded.reverse().toString();
    }
}