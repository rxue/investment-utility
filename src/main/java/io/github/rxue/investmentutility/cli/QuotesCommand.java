package io.github.rxue.investmentutility.cli;

import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.SecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary.YahooSecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.util.ErrorResult.ResponseErrorResult;
import io.github.rxue.investmentutility.v2.util.ErrorResult.TechnicalErrorResult;
import io.github.rxue.investmentutility.v2.vo.FormattedNumber;
import io.github.rxue.investmentutility.v2.vo.MetricValues;
import io.github.rxue.investmentutility.v2.vo.Pair;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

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

    @Override
    public Integer call() {
        if (sortBy != null && !metrics.contains(sortBy)) {
            throw new ParameterException(spec.commandLine(), "--sort-by metric " + sortBy + " must be one of METRICS");
        }
        SequencedSet<String> tickerSymbolSet = tickerSymbols();
        long findStartNanos = System.nanoTime();
        Pair<List<ErrorResult<MetricValues>>, List<MetricValues>> errorsAndQuotes = newFetcher().fetch(tickerSymbolSet, metrics);
        double findSeconds = (System.nanoTime() - findStartNanos) / 1_000_000_000.0;

        List<ErrorResult<MetricValues>> errors = errorsAndQuotes.left();
        List<MetricValues> securityQuotes = new ArrayList<>(errorsAndQuotes.right());
        printErrors(tickerSymbolSet, securityQuotes, errors);
        if (sortBy != null) {
            securityQuotes.sort(MetricValues.comparatorBy(sortBy));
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
        return errors.isEmpty() ? 0 : 1;
    }

    /**
     * An error does not carry its ticker symbol. The failed ticker symbols are those without fetched quotes, and the
     * errors come in the order of the ticker symbols, so the n-th error belongs to the n-th failed ticker symbol.
     */
    private void printErrors(SequencedSet<String> tickerSymbols, List<MetricValues> securityQuotes,
                             List<ErrorResult<MetricValues>> errors) {
        Set<String> fetchedTickerSymbols = securityQuotes.stream()
                .map(MetricValues::getSecurityId)
                .collect(Collectors.toSet());
        Iterator<String> failedTickerSymbols = tickerSymbols.stream()
                .filter(tickerSymbol -> !fetchedTickerSymbols.contains(tickerSymbol))
                .iterator();
        PrintWriter err = spec.commandLine().getErr();
        for (ErrorResult<MetricValues> error : errors) {
            String tickerSymbol = failedTickerSymbols.hasNext() ? failedTickerSymbols.next() : "?";
            switch (error) {
                case ResponseErrorResult(int statusCode, String description) ->
                        err.println(tickerSymbol + ": Yahoo answered " + statusCode + ": " + description);
                case TechnicalErrorResult(String description, Throwable cause) ->
                        err.println(tickerSymbol + ": " + description + ": " + cause);
            }
        }
    }

    private static List<String> toRow(MetricValues metricValues) {
        List<String> row = new ArrayList<>(List.of(metricValues.getSecurityId()));
        metricValues.values().forEach(value -> row.add(display(value)));
        return row;
    }

    private static String display(Comparable<?> value) {
        return value instanceof FormattedNumber formattedNumber ? formattedNumber.formatted() : String.valueOf(value);
    }

    /**
     * @return a fetcher whose HTTP client keeps the cookie that Yahoo's crumb is bound to; the crumb is shared by
     * all fetches
     */
    private static SecurityQuoteFetcher newFetcher() {
        HttpClient httpClient = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        return new YahooSecurityQuoteFetcher(httpClient);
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
