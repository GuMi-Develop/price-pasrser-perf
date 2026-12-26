package com.example.priceparser.parsing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Источники по приоритету: JSON-LD, микроразметка, meta-теги, обычная вёрстка. */
@Component
public class PageParser {
    public record Data(String title, String description, BigDecimal price, String publishedAt) { }

    private final ObjectMapper mapper = new ObjectMapper(); // потокобезопасен при чтении

    public Data parse(String html) {
        Document doc = Jsoup.parse(html);
        JsonNode ld = findProduct(doc);

        String title = first(ld.path("name").asText(null),
                attr(doc, "meta[property=og:title]"), text(doc, "h1"), doc.title());
        String description = first(ld.path("description").asText(null),
                attr(doc, "meta[property=og:description]"), attr(doc, "meta[name=description]"),
                text(doc, "#product_description + p"));
        JsonNode offers = ld.path("offers");
        if (offers.isArray()) offers = offers.path(0);
        String price = first(offers.path("price").asText(null), offers.path("lowPrice").asText(null),
                attr(doc, "meta[property=product:price:amount]"), attr(doc, "[itemprop=price][content]"),
                text(doc, "[itemprop=price]"), text(doc, ".product_main .price_color"));
        String date = first(ld.path("datePublished").asText(null), ld.path("releaseDate").asText(null),
                attr(doc, "meta[property=article:published_time]"),
                attr(doc, "[itemprop=datePublished], [itemprop=releaseDate]"));

        BigDecimal parsed = PriceText.parse(price);
        if (title == null || parsed == null) {
            throw new IllegalStateException("На странице не найдены название или цена товара");
        }
        return new Data(cut(title, 500), cut(description, 1000), parsed, date);
    }

    private JsonNode findProduct(Document doc) {
        for (Element script : doc.select("script[type=application/ld+json]")) {
            try {
                JsonNode root = mapper.readTree(script.data());
                JsonNode nodes = root.has("@graph") ? root.get("@graph") : root;
                for (JsonNode node : nodes.isArray() ? nodes : java.util.List.of(nodes)) {
                    if ("Product".equals(node.path("@type").asText())) return node;
                }
            } catch (Exception ignored) {
                // битый JSON-LD: переходим к другим источникам
            }
        }
        return mapper.createObjectNode();
    }

    private static String attr(Document doc, String query) {
        Element e = doc.selectFirst(query);
        return e == null ? null : e.attr("content");
    }

    private static String text(Document doc, String query) {
        Element e = doc.selectFirst(query);
        return e == null ? null : e.text();
    }

    private static String first(String... values) {
        for (String v : values) if (v != null && !v.isBlank()) return v.trim();
        return null;
    }

    private static String cut(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
