package com.example.priceparser.catalog;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(indexes = {
        @Index(name = "idx_product_price", columnList = "price, id"),
        @Index(name = "idx_product_title", columnList = "title, id"),
        @Index(name = "idx_product_published", columnList = "publishedAt, id"),
        @Index(name = "idx_product_updated", columnList = "updatedAt, id")
})
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false, length = 2048)
    private String url;
    @Column(length = 500)
    private String title;
    @Column(length = 1000)
    private String description;
    private BigDecimal price;
    private String publishedAt;
    private Instant updatedAt;

    protected Product() { }

    public Product(String url) { this.url = url; }

    public void update(String title, String description, BigDecimal price, String publishedAt) {
        this.title = title;
        this.description = description;
        this.price = price;
        this.publishedAt = publishedAt;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getUrl() { return url; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public String getPublishedAt() { return publishedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
