package io.github.rxue.investmentutility.cli;

import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.SingleSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary.YahooSingleSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.toCollection;

@Command(name = "quotes", description = "Prints quote metrics of a security", mixinStandardHelpOptions = true)
public class QuotesCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(index = "0", arity = "1", paramLabel = "METRICS", split = ",",
            description = "Comma separated metric names. Valid values: ${COMPLETION-CANDIDATES}")
    private SequencedSet<QuoteMetric> metrics;

    @Parameters(index = "1", paramLabel = "TICKER_SYMBOLS_OR_CSV", description = "Ticker symbols delimited by comma, e.g. AAPL,PFE, or the csv storing ticker symbols")
    private String tickerSymbolsOrCsv;

    @Option(names = "--sort-by", paramLabel = "METRIC",
            description = "Metric to sort the result ascending by, must be one of METRICS")
    private QuoteMetric sortBy;

    @Option(names = "--concurrent",
            description = "Fetch the ticker symbols concurrently using an executor service")
    private boolean concurrent;

    private record SecurityQuote(String tickerSymbol, SequencedMap<QuoteMetric, Comparable<?>> values) {
    }

    @Override
    public Integer call() {
        if (sortBy != null && !metrics.contains(sortBy)) {
            throw new ParameterException(spec.commandLine(), "--sort-by metric " + sortBy + " must be one of METRICS");
        }
        SequencedSet<String> tickerSymbolSet = tickerSymbols();
        long findStartNanos = System.nanoTime();
        SequencedMap<String, Result<SequencedMap<QuoteMetric, Comparable<?>>>> results = fetchAll(tickerSymbolSet);
        double findSeconds = (System.nanoTime() - findStartNanos) / 1_000_000_000.0;

        PrintWriter err = spec.commandLine().getErr();
        List<SecurityQuote> securityQuotes = new ArrayList<>();
        results.forEach((tickerSymbol, result) -> {
            switch (result) {
                case Result.Success(var values) -> securityQuotes.add(new SecurityQuote(tickerSymbol, values));
                case Result.ResponseError(int statusCode, String description) ->
                        err.println(tickerSymbol + ": Yahoo answered " + statusCode + ": " + description);
                case Result.TechnicalError(String description, Throwable cause) ->
                        err.println(tickerSymbol + ": " + description + ": " + cause);
            }
        });
        if (sortBy != null) {
            @SuppressWarnings("unchecked")
            Comparator<SecurityQuote> comparator = Comparator.comparing(
                    (SecurityQuote securityQuote) -> (Comparable<Object>) securityQuote.values().get(sortBy),
                    Comparator.nullsLast(Comparator.naturalOrder()));
            securityQuotes.sort(comparator);
        }

        List<String> labels = new ArrayList<>(List.of("Symbol"));
        metrics.forEach(metric -> labels.add(metric.label()));
        List<List<String>> rows = securityQuotes.stream()
                .map(QuotesCommand::toRow)
                .toList();
        String rowFormat = IntStream.range(0, labels.size())
                .mapToObj(i -> "%-" + Math.max(labels.get(i).length(),
                        rows.stream().mapToInt(row -> row.get(i).length()).max().orElse(0)) + "s")
                .collect(Collectors.joining("  ")) + "%n";
        PrintWriter out = spec.commandLine().getOut();
        out.printf(rowFormat, labels.toArray());
        rows.forEach(row -> out.printf(rowFormat, row.toArray()));
        out.printf("Fetched in %.3f seconds%n", findSeconds);
        return securityQuotes.size() == results.size() ? 0 : 1;
    }

    private static List<String> toRow(SecurityQuote securityQuote) {
        List<String> row = new ArrayList<>(List.of(securityQuote.tickerSymbol()));
        securityQuote.values().values().forEach(value -> row.add(display(value)));
        return row;
    }

    private static String display(Comparable<?> value) {
        return value instanceof FormattedNumber formattedNumber ? formattedNumber.formatted() : String.valueOf(value);
    }

    /**
     * @return the result of every ticker symbol, in the given order
     */
    private SequencedMap<String, Result<SequencedMap<QuoteMetric, Comparable<?>>>> fetchAll(SequencedSet<String> tickerSymbols) {
        SingleSecurityQuoteFetcher fetcher = newFetcher();
        SequencedMap<String, Result<SequencedMap<QuoteMetric, Comparable<?>>>> results = new LinkedHashMap<>();
        if (!concurrent) {
            tickerSymbols.forEach(tickerSymbol -> results.put(tickerSymbol, fetcher.fetch(tickerSymbol, metrics)));
            return results;
        }
        SequencedMap<String, Future<Result<SequencedMap<QuoteMetric, Comparable<?>>>>> futures = new LinkedHashMap<>();
        // close() waits for all submitted fetches to finish
        try (ExecutorService executor = Executors.newFixedThreadPool(10)) {
            tickerSymbols.forEach(tickerSymbol ->
                    futures.put(tickerSymbol, executor.submit(() -> fetcher.fetch(tickerSymbol, metrics))));
        }
        futures.forEach((tickerSymbol, future) -> results.put(tickerSymbol,
                future.state() == Future.State.SUCCESS ? future.resultNow()
                        : new Result.TechnicalError<>("Fetch failed", future.exceptionNow())));
        return results;
    }

    /**
     * @return a fetcher whose HTTP client keeps the cookie that Yahoo's crumb is bound to; it is thread safe, the
     * crumb is shared by all fetches
     */
    private static SingleSecurityQuoteFetcher newFetcher() {
        HttpClient httpClient = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        return new YahooSingleSecurityQuoteFetcher(httpClient, new ObjectMapper());
    }

    /**
     * @return ticker symbols given directly, or the non-blank values of the first column of the csv file, excluding the header row,
     * in case a csv file path is given
     */
    private SequencedSet<String> tickerSymbols() {
        if (!tickerSymbolsOrCsv.toLowerCase().endsWith(".csv")) {
            return Arrays.stream(tickerSymbolsOrCsv.split(","))
                    .collect(toCollection(LinkedHashSet::new));
        }
        CSVFormat csvFormat = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();
        try (CSVParser csvParser = CSVParser.parse(Path.of(tickerSymbolsOrCsv), StandardCharsets.UTF_8, csvFormat)) {
            return csvParser.stream()
                    .map(csvRecord -> csvRecord.get(0))
                    .map(String::trim)
                    .filter(tickerSymbol -> !tickerSymbol.isEmpty())
                    .collect(toCollection(LinkedHashSet::new));
        } catch (IOException e) {
            throw new ParameterException(spec.commandLine(), "Failed to read csv file " + tickerSymbolsOrCsv + ": " + e, e);
        }
    }
}
