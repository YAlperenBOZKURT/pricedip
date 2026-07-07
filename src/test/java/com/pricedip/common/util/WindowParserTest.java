package com.pricedip.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class WindowParserTest {

    @ParameterizedTest
    @CsvSource({
            "30d,  P30D",
            "7d,   P7D",
            "365d, P365D",
            "24h,  PT24H",
            "90m,  PT90M",
            "1h,   PT1H",
            "' 30D ', P30D", // trimmed and case-insensitive
    })
    void parsesDayHourMinuteWindows(String input, Duration expected) {
        assertThat(WindowParser.parse(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "30", "d", "0d", "-5d", "366d", "30x", "abc", "1.5d"})
    void rejectsInvalidOrOutOfRangeWindows(String input) {
        assertThatThrownBy(() -> WindowParser.parse(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid window");
    }
}
