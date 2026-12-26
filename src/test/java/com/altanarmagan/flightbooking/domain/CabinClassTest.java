package com.altanarmagan.flightbooking.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CabinClassTest {

    @Test
    void businessCostsThreeTimesTheEconomyFare() {
        BigDecimal base = new BigDecimal("189.99");
        assertThat(CabinClass.ECONOMY.priceFor(base)).isEqualByComparingTo("189.99");
        assertThat(CabinClass.BUSINESS.priceFor(base)).isEqualByComparingTo("569.97");
    }

    @Test
    void pricesAlwaysHaveTwoDecimals() {
        assertThat(CabinClass.ECONOMY.priceFor(new BigDecimal("49")).toPlainString()).isEqualTo("49.00");
    }
}
