package com.example.priceparser.catalog;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProductCatalog {
    private final ProductRepository repository;
    private final Counter saved;

    public ProductCatalog(ProductRepository repository, MeterRegistry registry) {
        this.repository = repository;
        this.saved = Counter.builder("parser.saved").description("Записи, сохранённые в БД").register(registry);
        Gauge.builder("parser.db.records", repository, ProductRepository::count).register(registry);
    }

    /** Один SELECT ... IN на всю пачку вместо запроса на каждый URL. */
    @Transactional
    public void saveAll(List<ParsedProduct> items) {
        Map<String, Product> existing = repository.findByUrlIn(items.stream().map(ParsedProduct::url).toList())
                .stream().collect(Collectors.toMap(Product::getUrl, Function.identity()));
        List<Product> products = items.stream().map(item -> {
            Product p = existing.getOrDefault(item.url(), new Product(item.url()));
            p.update(item.title(), item.description(), item.price(), item.publishedAt());
            return p;
        }).toList();
        repository.saveAll(products);
        saved.increment(products.size()); // счётчик операций сохранения (вставки и обновления)
    }

    @Transactional(readOnly = true)
    public List<String> knownUrls() {
        return repository.findAll().stream().map(Product::getUrl).filter(u -> u.startsWith("http")).toList();
    }
}
