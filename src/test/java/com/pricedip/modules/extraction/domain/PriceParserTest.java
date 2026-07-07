package com.pricedip.modules.extraction.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PriceParserTest {

    @ParameterizedTest
    @CsvSource({
            "1299,               1299.00",
            "1299.00,            1299.00",
            "'1,299.00',         1299.00",   // US grouping
            "'1.299,00',         1299.00",   // TR/EU grouping
            "'1.299',            1299.00",   // TR grouping without decimals
            "'1,299',            1299.00",   // US grouping without decimals
            "'₺1.299,00',        1299.00",
            "'$ 29.99',          29.99",
            "'TRY 1299',         1299.00",
            "'1 299,00',         1299.00",   // space grouping
            "'12.345.678,90',    12345678.90",
            "'Now only 749.00 USD', 749.00",
            "'4.449,90 TL',      4449.90",
            "'59,50 €',          59.50",
            "'0.5',              0.50",
    })
    void parsesLocaleFormats(String raw, BigDecimal expected) {
        assertThat(PriceParser.parse(raw)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "no numbers here", "free!", "-12.50", "0", "0.00"})
    void rejectsBlankNonNumericAndNonPositive(String raw) {
        assertThat(PriceParser.parse(raw)).isEmpty();
    }

    @Test
    void rejectsNull() {
        assertThat(PriceParser.parse(null)).isEmpty();
    }

    @Test
    void nonBreakingSpacesAreTreatedAsSpaces() {
        assertThat(PriceParser.parse("1\u00A0299,00")).contains(new BigDecimal("1299.00"));
    }

    @Test
    void rejectsAbsurdlyLargeValues() {
        assertThat(PriceParser.parse("999999999999")).isEmpty();
    }

    @Test
    void neverReturnsZeroForUnreadableInput() {
        // "correct or honestly empty" - an unreadable price must not become 0
        Optional<BigDecimal> result = PriceParser.parse("price unavailable");
        assertThat(result).isEmpty();
    }
}
