package com.example.priceparser;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class AppConfig {

    /** Кастомный пул: фиксированное число потоков и ограниченная очередь. */
    @Bean(destroyMethod = "shutdown")
    public ExecutorService parserExecutor(@Value("${parser.threads}") int threads,
                                          @Value("${parser.queue-capacity}") int capacity) {
        AtomicInteger number = new AtomicInteger();
        return new ThreadPoolExecutor(threads, threads, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(capacity),
                task -> new Thread(task, "parser-" + number.incrementAndGet()),
                // очередь полна: задачу выполняет вызывающий поток (backpressure)
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    @Bean
    public WebClient webClient(WebClient.Builder builder) {
        HttpClient http = HttpClient.create()
                .followRedirect(true)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                .responseTimeout(Duration.ofSeconds(10));
        return builder
                .clientConnector(new ReactorClientHttpConnector(http))
                .defaultHeader("User-Agent", "Mozilla/5.0 (compatible; StudyPriceParser/1.0)")
                .codecs(c -> c.defaultCodecs().maxInMemorySize(5 * 1024 * 1024))
                .build();
    }
}
