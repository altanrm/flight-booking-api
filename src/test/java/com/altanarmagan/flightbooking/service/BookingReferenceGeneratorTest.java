package com.altanarmagan.flightbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class BookingReferenceGeneratorTest {

    private final BookingReferenceGenerator generator = new BookingReferenceGenerator();

    @Test
    void referencesHaveSixUnambiguousCharacters() {
        for (int i = 0; i < 1_000; i++) {
            assertThat(generator.next(ref -> false)).matches("[A-HJ-NP-Z2-9]{6}");
        }
    }

    @Test
    void referencesAreSpreadOut() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            seen.add(generator.next(ref -> false));
        }
        assertThat(seen).hasSizeGreaterThan(9_990);  // 32^6 ≈ 1 billion combinations
    }

    @Test
    void triesAgainWhenAReferenceIsTaken() {
        AtomicInteger calls = new AtomicInteger();
        String reference = generator.next(ref -> calls.incrementAndGet() < 3);
        assertThat(reference).hasSize(6);
        assertThat(calls).hasValue(3);
    }

    @Test
    void givesUpAfterTooManyCollisions() {
        assertThatThrownBy(() -> generator.next(ref -> true)).isInstanceOf(IllegalStateException.class);
    }
}
