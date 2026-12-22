package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.marketquote.SecurityQuoteFetcher;
import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.MetricValueTable;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.Pair;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.util.*;

import static io.github.rxue.investmentutility.util.Util.getRequestTimeoutSeconds;

public class YahooSecurityQuoteFetcher implements SecurityQuoteFetcher {
    private final HttpClient httpClient;
    private static final int REQUEST_TIMEOUT_IN_SECOND = getRequestTimeoutSeconds();
    /**
     * @param httpClient must keep cookies, since Yahoo's crumb is bound to the cookie it sets
     */
    public YahooSecurityQuoteFetcher(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * Fetches the securities one after another. The fx rate of each currency is fetched at most once per call.
     * <p>
     * A security whose quote was fetched but whose price could not be converted to euro is in both results: in the
     * table with a null euro price and its other values, among the errors with the reason.
     *
     * @return the errors on the left and the table of fetched metric values on the right, its columns in the order
     * of the given metrics and its rows in the order of the given security ids
     */
    @Override
    public Pair<Map<String,Failure>,MetricValueTable> fetch(SequencedSet<String> yahooSymbols, SequencedSet<QuoteMetric> quoteMetrics) {
        Map<String,Failure> securitiesFailedInFetch = new HashMap<>();
        MetricValueTable.Builder successResult = new MetricValueTable.Builder(quoteMetrics);
        SingleSecurityQuoteFetcher singleFetcher = new SingleSecurityQuoteFetcher(httpClient, REQUEST_TIMEOUT_IN_SECOND,
                new ObjectMapper(),
                quoteMetrics,
                new HashMap<>());
        boolean fetch = true;
        for (String yahooSymbol : yahooSymbols) {
            if (fetch) {
                switch (singleFetcher.fetch(yahooSymbol)) {
                    case Failure.ResponseError responseError ->
                            securitiesFailedInFetch.put(yahooSymbol, responseError);
                    case Failure.TechnicalError technicalError -> {
                        securitiesFailedInFetch.put(yahooSymbol, technicalError);
                        fetch = false;
                    }
                    case Result.Success<Comparable<?>[]>(Comparable<?>[] row) -> {
                        // row[0] is the security id, row[i] the value of the i-th metric
                        int columnIndex = 1;
                        for (QuoteMetric quoteMetric : quoteMetrics) {
                            successResult.add(yahooSymbol, quoteMetric, row[columnIndex++]);
                        }
                    }
                }
            } else {
                securitiesFailedInFetch.put(yahooSymbol, new Failure.TechnicalError("Task aborted due to technical problems such as network error or thread interruption", null));
            }
        }
        return new Pair<>(Collections.unmodifiableMap(securitiesFailedInFetch),successResult.build());
    }



}
