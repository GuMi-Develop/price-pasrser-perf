package com.example.priceparser.parsing;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class ParserController {
    public record ParseRequest(List<String> urls) { }

    private final ParsingService parsing;

    public ParserController(ParsingService parsing) { this.parsing = parsing; }

    @PostMapping("/post")
    public List<ParsingService.Result> post(@RequestBody ParseRequest request) {
        List<String> urls = request.urls();
        if (urls == null || urls.isEmpty() || urls.size() > 50
                || urls.stream().anyMatch(u -> u == null || !u.matches("https?://\\S+"))) {
            throw new IllegalArgumentException("Нужно от 1 до 50 ссылок http(s) в поле urls");
        }
        return parsing.parseAll(urls);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
