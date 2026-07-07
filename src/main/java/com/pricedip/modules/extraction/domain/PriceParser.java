package com.pricedip.modules.extraction.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses locale formatted price strings like "1.299,00" or "1,299.00" into BigDecimal. */
public final class PriceParser {

    private static final Pattern NUMBER_RUN = Pattern.compile("\\d(?:[\\d.,\\s]*\\d)?");

    private static final BigDecimal MAX_PLAUSIBLE = new BigDecimal("100000000");

    private PriceParser() {
    }

    public static Optional<BigDecimal> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String cleaned = raw.replace('\u00A0', ' ').replace('\u202F', ' ').trim();

        Matcher m = NUMBER_RUN.matcher(cleaned);
        if (!m.find()) {
            return Optional.empty();
        }
        if (m.start() > 0 && cleaned.charAt(m.start() - 1) == '-') {
            return Optional.empty(); // negative is never a product price
        }
        String normalized = normalizeSeparators(m.group().replace(" ", ""));
        if (normalized == null) {
            return Optional.empty();
        }
        try {
            BigDecimal value = new BigDecimal(normalized);
            if (value.signum() <= 0 || value.compareTo(MAX_PLAUSIBLE) > 0) {
                return Optional.empty();
            }
            return Optional.of(value.setScale(2, RoundingMode.HALF_UP));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    // both separators: the last one is decimal. A single separator is decimal
    // only when it appears once with 1-2 trailing digits, otherwise it's
    // grouping and every group must be 3 digits (rejects dates like 12.05.2026).
    private static String normalizeSeparators(String s) {
        int lastDot = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');

        if (lastDot >= 0 && lastComma >= 0) {
            char decimal = lastDot > lastComma ? '.' : ',';
            char grouping = decimal == '.' ? ',' : '.';
            int decimalIndex = Math.max(lastDot, lastComma);
            String intPart = s.substring(0, decimalIndex);
            String fraction = s.substring(decimalIndex + 1);
            if (fraction.isEmpty() || fraction.length() > 2 || !fraction.chars().allMatch(Character::isDigit)) {
                return null;
            }
            if (intPart.indexOf(decimal) >= 0 || !validGrouping(intPart, grouping)) {
                return null;
            }
            return intPart.replace(String.valueOf(grouping), "") + "." + fraction;
        }

        char sep = lastDot >= 0 ? '.' : (lastComma >= 0 ? ',' : 0);
        if (sep == 0) {
            return s;
        }
        int sepIndex = s.lastIndexOf(sep);
        boolean occursOnce = s.indexOf(sep) == sepIndex;
        int trailingDigits = s.length() - sepIndex - 1;
        if (occursOnce && trailingDigits >= 1 && trailingDigits <= 2) {
            return s.replace(sep, '.');
        }
        if (!validGrouping(s, sep)) {
            return null;
        }
        return s.replace(String.valueOf(sep), "");
    }

    private static boolean validGrouping(String intPart, char grouping) {
        String[] groups = intPart.split(Pattern.quote(String.valueOf(grouping)), -1);
        if (groups[0].isEmpty() || groups[0].length() > 3) {
            return false;
        }
        for (int i = 1; i < groups.length; i++) {
            if (groups[i].length() != 3) {
                return false;
            }
        }
        return true;
    }
}
