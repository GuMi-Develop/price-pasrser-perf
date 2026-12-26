package com.example.priceparser.catalog;

import java.math.BigDecimal;

/** Контракт между контекстами parsing и catalog. */
public record ParsedProduct(String url, String title, String description, BigDecimal price, String publishedAt) { }
