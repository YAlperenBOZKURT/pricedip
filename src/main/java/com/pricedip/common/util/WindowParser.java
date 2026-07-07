package com.pricedip.common.util;

import java.time.Duration;

/** Parses "30d" / "24h" / "90m" window params, capped at 365 days. */
public final class WindowParser {

    private static final Duration MAX = Duration.ofDays(365);

    private WindowParser() {
    }

    public static Duration parse(String window) {
        try {
            String w = window.trim().toLowerCase();
            long amount = Long.parseLong(w.substring(0, w.length() - 1));
            Duration parsed = switch (w.charAt(w.length() - 1)) {
                case 'd' -> Duration.ofDays(amount);
                case 'h' -> Duration.ofHours(amount);
                case 'm' -> Duration.ofMinutes(amount);
                default -> throw new IllegalArgumentException();
            };
            if (parsed.isNegative() || parsed.isZero() || parsed.compareTo(MAX) > 0) {
                throw new IllegalArgumentException();
            }
            return parsed;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                    "Invalid window '%s' - use e.g. 30d, 24h, 90m (max 365d)".formatted(window));
        }
    }
}
