package com.example.priceparser.parsing;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ParserTest {
    @Test
    void parsesPriceFormats() {
        assertEquals(new BigDecimal("1299.99"), PriceText.parse("1 299,99 ₽"));
        assertEquals(new BigDecimal("1299.99"), PriceText.parse("$1,299.99"));
        assertEquals(new BigDecimal("1299"), PriceText.parse("1.299 руб."));
        assertNull(PriceText.parse("нет в наличии"));
    }

    @Test
    void parsesMetaTags() {
        var data = new PageParser().parse("<meta property='og:title' content='Чай'>"
                + "<meta property='product:price:amount' content='250'>");
        assertEquals("Чай", data.title());
        assertEquals(new BigDecimal("250"), data.price());
    }
}
