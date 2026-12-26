package com.example.priceparser.catalog;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AnswerService {
    private final ProductRepository repository;

    public AnswerService(ProductRepository repository) { this.repository = repository; }

    public List<Product> find(String query, String sortBy, String direction, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page >= 0, size от 1 до 100");
        }
        if (!direction.equalsIgnoreCase("asc") && !direction.equalsIgnoreCase("desc")) {
            throw new IllegalArgumentException("direction: asc или desc");
        }
        Comparator<Product> comparator = comparator(sortBy, direction.equalsIgnoreCase("desc"));
        return repository.findAll().parallelStream()
                .filter(p -> query.isEmpty() || contains(p.getTitle(), query))
                .sorted(comparator)
                .skip((long) page * size)
                .limit(size)
                .toList();
    }

    /** Сортировка и пагинация в БД по индексу: в память попадает только одна страница. */
    public List<Product> findInDb(String sortBy, String direction, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page >= 0, size от 1 до 100");
        comparator(sortBy, false); // проверка имени поля
        Sort.Direction dir = Sort.Direction.fromString(direction);
        return repository.findAll(PageRequest.of(page, size, Sort.by(dir, sortBy, "id"))).getContent();
    }

    /** Поиск без учёта регистра без создания новых строк. */
    private static boolean contains(String text, String part) {
        for (int i = 0; i <= text.length() - part.length(); i++) {
            if (text.regionMatches(true, i, part, 0, part.length())) return true;
        }
        return false;
    }

    private Comparator<Product> comparator(String sortBy, boolean desc) {
        Comparator<Product> main = switch (sortBy) {
            case "price" -> by(Product::getPrice, desc);
            case "title" -> by(Product::getTitle, desc);
            case "publishedAt" -> by(Product::getPublishedAt, desc);
            case "updatedAt" -> by(Product::getUpdatedAt, desc);
            default -> throw new IllegalArgumentException("sortBy: price, title, publishedAt, updatedAt");
        };
        return main.thenComparing(Product::getId); // стабильная пагинация
    }

    /** Пустые значения всегда в конце. */
    private static <T extends Comparable<? super T>> Comparator<Product> by(
            java.util.function.Function<Product, T> field, boolean desc) {
        Comparator<T> order = desc ? Comparator.reverseOrder() : Comparator.naturalOrder();
        return Comparator.comparing(field, Comparator.nullsLast(order));
    }
}
