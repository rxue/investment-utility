package io.github.rxue.investmentutility.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.marketquote.SecurityQuoteFetcher;
import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.Result;
import io.github.rxue.investmentutility.vo.MetricValues;
import io.github.rxue.investmentutility.vo.Pair;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.util.*;

public class YahooSecurityQuoteFetcher implements SecurityQuoteFetcher {
    private final HttpClient httpClient;

    /**
     * @param httpClient must keep cookies, since Yahoo's crumb is bound to the cookie it sets
     */
    public YahooSecurityQuoteFetcher(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * Fetches the securities one after another. The fx rate of each currency is fetched at most once per call.
     * <p>
     * A security whose quote was fetched but whose price could not be converted to euro is in both maps: on the right
     * with a null euro price and its other values, on the left with the reason.
     *
     * @return the errors on the left and the fetched metric values on the right, each in the order of the given
     * security ids
     */
    @Override
    public Pair<Map<String, Failure<MetricValues>>,SequencedMap<String, MetricValues>> fetch(SequencedSet<String> yahooSymbols, SequencedSet<QuoteMetric> quoteMetrics) {
        Map<String,Failure<MetricValues>> securitiesFailedInFetch = new HashMap<>();
        SequencedMap<String,MetricValues> successResult = new LinkedHashMap<>();
        SingleSecurityQuoteFetcher singleFetcher = new SingleSecurityQuoteFetcher(httpClient,
                new ObjectMapper(),
                quoteMetrics,
                new HashMap<>());
        boolean fetch = true;
        for (String yahooSymbol : yahooSymbols) {
            Result<MetricValues> fetchedValues;
            if (fetch) {
                fetchedValues = singleFetcher.fetch(yahooSymbol);
                switch (fetchedValues) {
                    case Failure.ResponseError<MetricValues>(int statusCode, String cause) ->
                            securitiesFailedInFetch.put(yahooSymbol, new Failure.ResponseError<>(statusCode, cause));
                    case Failure.TechnicalError<MetricValues> (String description ,Throwable cause) -> {
                        securitiesFailedInFetch.put(yahooSymbol, new Failure.TechnicalError<>(description, cause));
                        fetch = false;
                    }
                    case Result.Success<MetricValues> s -> successResult.put(yahooSymbol, s.value());
                }
            } else {
                securitiesFailedInFetch.put(yahooSymbol, new Failure.TechnicalError<>("Task aborted due to technical problems such as network error or thread interruption", null));
            }
        }
        return new Pair<>(Collections.unmodifiableMap(securitiesFailedInFetch),Collections.unmodifiableSequencedMap(successResult));
    }



}
