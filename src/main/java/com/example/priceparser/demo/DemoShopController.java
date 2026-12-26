package com.example.priceparser.demo;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Встроенный учебный магазин: проверка работает без интернета и блокировок. */
@RestController
public class DemoShopController {
    private static final String[][] ITEMS = {
            {"Ноутбук", "89990", "14 дюймов, 16 ГБ ОЗУ", "2026-03-10"},
            {"Смартфон", "45990", "OLED-экран, 256 ГБ", "2026-05-21"},
            {"Наушники", "7990", "Беспроводные, с шумоподавлением", "2026-01-15"},
            {"Клавиатура", "5490", "Механическая, с подсветкой", "2025-11-02"},
            {"Монитор", "24990", "27 дюймов, 165 Гц", "2026-08-30"}
    };

    @GetMapping(value = "/demo/products/{id}", produces = "text/html;charset=UTF-8")
    public String product(@PathVariable int id) {
        if (id < 1 || id > ITEMS.length) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        String[] i = ITEMS[id - 1];
        return """
                <html><head><script type="application/ld+json">
                {"@type":"Product","name":"%s","description":"%s","datePublished":"%s",
                 "offers":{"price":"%s","priceCurrency":"RUB"}}
                </script></head><body><h1>%s</h1></body></html>
                """.formatted(i[0], i[2], i[3], i[1], i[0]);
    }
}
