package com.example.priceparser.parsing;

import com.example.priceparser.catalog.ParsedProduct;
import com.example.priceparser.catalog.ProductCatalog;
import io.micrometer.context.ContextExecutorService;
import io.micrometer.context.ContextSnapshotFactory;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

@Service
public class ParsingService {
    public record Result(String url, String status, String error) { }
    private record Outcome(Result result, ParsedProduct product) { }

    private static final Logger log = LoggerFactory.getLogger(ParsingService.class);

    private final WebClient webClient;
    private final PageParser parser;
    private final ProductCatalog catalog;
    private final ExecutorService executor;
    private final ObservationRegistry observations;
    private final Counter success;
    private final Counter errors;
    private final Set<String> tracked = ConcurrentHashMap.newKeySet();
    private final Set<String> inProgress = ConcurrentHashMap.newKeySet();

    public ParsingService(WebClient webClient, PageParser parser, ProductCatalog catalog,
                          ExecutorService parserExecutor, ObservationRegistry observations,
                          MeterRegistry meters) {
        this.webClient = webClient;
        this.parser = parser;
        this.catalog = catalog;
        ContextSnapshotFactory snapshots = ContextSnapshotFactory.builder().build();
        // переносит контекст трейса в потоки пула
        this.executor = ContextExecutorService.wrap(parserExecutor, () -> snapshots.captureAll());
        this.observations = observations;
        this.success = meters.counter("parser.success");
        this.errors = meters.counter("parser.errors");
    }

    public void track(String url) { tracked.add(url); }

    public Set<String> tracked() { return Set.copyOf(tracked); }

    public List<Result> parseAll(Collection<String> urls) {
        return timed("parser.batch", () -> process(urls));
    }

    private List<Result> process(Collection<String> urls) {
        List<Result> results = new ArrayList<>();
        List<String> claimed = new ArrayList<>();
        for (String url : new LinkedHashSet<>(urls)) {
            if (inProgress.add(url)) claimed.add(url);
            else results.add(new Result(url, "SKIPPED", "Уже обрабатывается"));
        }
        try {
            List<CompletableFuture<Outcome>> futures = claimed.stream()
                    .map(url -> CompletableFuture.supplyAsync(() -> timed("parser.url", () -> load(url)), executor))
                    .toList();
            List<Outcome> outcomes = futures.stream().map(CompletableFuture::join).toList();
            List<ParsedProduct> products = outcomes.stream().map(Outcome::product).filter(Objects::nonNull).toList();
            String saveError = null;
            try {
                timed("parser.save", () -> { catalog.saveAll(products); return null; });
            } catch (Exception e) {
                log.error("Ошибка сохранения", e);
                saveError = e.getMessage();
            }
            for (Outcome o : outcomes) {
                Result r = o.result();
                if (o.product() != null && saveError != null) r = new Result(r.url(), "ERROR", saveError);
                if (r.status().equals("OK")) {
                    success.increment();
                    tracked.add(r.url());
                } else {
                    errors.increment();
                }
                results.add(r);
            }
            return results;
        } finally {
            claimed.forEach(inProgress::remove);
        }
    }

    private Outcome load(String url) {
        try {
            String html = timed("parser.fetch", () -> webClient.get().uri(URI.create(url))
                    .retrieve().bodyToMono(String.class).block());
            PageParser.Data d = timed("parser.parse", () -> parser.parse(html == null ? "" : html));
            return new Outcome(new Result(url, "OK", null),
                    new ParsedProduct(url, d.title(), d.description(), d.price(), d.publishedAt()));
        } catch (Exception e) {
            log.warn("Ошибка {}: {}", url, e.getMessage());
            return new Outcome(new Result(url, "ERROR", e.getMessage()), null);
        }
    }

    /** Этап = метрика (таймер) + span в трейсе + строка лога с длительностью. */
    private <T> T timed(String stage, Supplier<T> action) {
        long start = System.nanoTime();
        try {
            return Observation.createNotStarted(stage, observations).observe(action);
        } finally {
            log.info("{}: {} мс", stage, (System.nanoTime() - start) / 1_000_000.0);
        }
    }
}
