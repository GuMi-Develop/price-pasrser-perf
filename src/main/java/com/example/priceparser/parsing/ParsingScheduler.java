package com.example.priceparser.parsing;

import com.example.priceparser.catalog.ProductCatalog;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ParsingScheduler {
    private final ParsingService service;
    private final ProductCatalog catalog;
    private final int port;

    public ParsingScheduler(ParsingService service, ProductCatalog catalog, @Value("${server.port}") int port) {
        this.service = service;
        this.catalog = catalog;
        this.port = port;
    }

    @PostConstruct
    void init() {
        for (int id = 1; id <= 5; id++) service.track("http://localhost:" + port + "/demo/products/" + id);
        catalog.knownUrls().forEach(service::track);
    }

    @Scheduled(initialDelayString = "${parser.initial-delay-ms}", fixedDelayString = "${parser.interval-ms}")
    public void refresh() {
        service.parseAll(service.tracked());
    }
}
