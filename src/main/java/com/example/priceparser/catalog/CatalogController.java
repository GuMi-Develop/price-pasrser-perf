package com.example.priceparser.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@RestController
public class CatalogController {
    private final AnswerService answers;
    private final ProductCatalog catalog;

    public CatalogController(AnswerService answers, ProductCatalog catalog) {
        this.answers = answers;
        this.catalog = catalog;
    }

    @GetMapping("/")
    public ResponseEntity<Void> home() {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create("/answer")).build();
    }

    /** Сортировка в памяти через parallelStream. */
    @GetMapping("/answer")
    public List<Product> answer(@RequestParam(defaultValue = "") String query,
                                @RequestParam(defaultValue = "price") String sortBy,
                                @RequestParam(defaultValue = "asc") String direction,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "10") int size) {
        return answers.find(query, sortBy, direction, page, size);
    }

    /** Оптимизированный вариант: сортировка в БД по индексу. */
    @GetMapping("/answer/db")
    public List<Product> answerDb(@RequestParam(defaultValue = "price") String sortBy,
                                  @RequestParam(defaultValue = "asc") String direction,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size) {
        return answers.findInDb(sortBy, direction, page, size);
    }

    /** Тестовые данные для нагрузочного теста. */
    @PostMapping("/seed")
    public Map<String, Integer> seed(@RequestParam(defaultValue = "10000") int count) {
        if (count < 1 || count > 50000) throw new IllegalArgumentException("count от 1 до 50000");
        catalog.saveAll(IntStream.range(0, count).mapToObj(i -> new ParsedProduct("seed://" + i,
                "Товар " + i, "Тестовая запись", BigDecimal.valueOf((i * 7919L) % 100_000), "2026-01-01")).toList());
        return Map.of("saved", count);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
