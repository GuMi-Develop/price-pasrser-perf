package com.example.priceparser.bench;

import com.example.priceparser.parsing.PageParser;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(1)
public class ParsingBenchmark {
    @Param({"10", "1000"})
    int pages;

    private final PageParser parser = new PageParser();
    private final Map<Integer, Integer> concurrent = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> synced = Collections.synchronizedMap(new HashMap<>());
    private List<String> html;

    @Setup
    public void setup() {
        html = Collections.nCopies(pages, "<meta property='og:title' content='Item'>"
                + "<meta property='product:price:amount' content='100'>");
    }

    @Benchmark
    public List<PageParser.Data> forLoop() {
        List<PageParser.Data> out = new ArrayList<>(pages);
        for (String page : html) out.add(parser.parse(page));
        return out;
    }

    @Benchmark
    public List<PageParser.Data> stream() { return html.stream().map(parser::parse).toList(); }

    @Benchmark
    public List<PageParser.Data> parallelStream() { return html.parallelStream().map(parser::parse).toList(); }

    @Benchmark
    @Threads(8)
    public Integer concurrentHashMap() { return concurrent.merge(1, 1, Integer::sum); }

    @Benchmark
    @Threads(8)
    public Integer synchronizedMap() { return synced.merge(1, 1, Integer::sum); }

    public static void main(String[] args) throws Exception {
        new Runner(new OptionsBuilder().include(ParsingBenchmark.class.getSimpleName())
                .addProfiler(GCProfiler.class).build()).run();
    }
}
