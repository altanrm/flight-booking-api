package com.altanarmagan.flightbooking.service;

import java.security.SecureRandom;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;

/**
 * Creates six-character booking references like "K7Q2XM". Letters and digits that are easy to
 * confuse when read out on the phone (0/O, 1/I) are left out.
 */
@Component
public class BookingReferenceGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int LENGTH = 6;
    private static final int MAX_ATTEMPTS = 10;

    private final SecureRandom random = new SecureRandom();

    /** Returns a reference for which {@code isTaken} is false. */
    public String next(Predicate<String> isTaken) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            String candidate = randomReference();
            if (!isTaken.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("could not find a free booking reference");
    }

    String randomReference() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
