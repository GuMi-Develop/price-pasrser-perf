package com.example.priceparser.parsing;

import java.math.BigDecimal;

/** Разбор цен вида "1 299,99 ₽", "$1,299.99", "£51.77". */
public final class PriceText {
    private PriceText() { }

    public static BigDecimal parse(String raw) {
        if (raw == null) return null;
        String s = raw.replaceAll("[^0-9.,]", "").replaceAll("^[.,]+|[.,]+$", "");
        if (s.isEmpty()) return null;
        int sep = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
        int tail = s.length() - sep - 1;
        try {
            if (sep >= 0 && tail <= 2) {
                return new BigDecimal(s.substring(0, sep).replaceAll("[.,]", "") + "." + s.substring(sep + 1));
            }
            return new BigDecimal(s.replaceAll("[.,]", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
