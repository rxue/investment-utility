package io.github.rxue.investmentutility.v2.marketquote.yahoofinance.quotesummary;

import io.github.rxue.investmentutility.v2.marketquote.QuoteMetric;
import io.github.rxue.investmentutility.v2.marketquote.SecurityQuoteFetcher;
import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.util.Result;
import io.github.rxue.investmentutility.v2.vo.MetricValues;
import io.github.rxue.investmentutility.v2.vo.Pair;

import java.net.http.HttpClient;
import java.util.*;

public class YahooSecurityQuoteFetcher implements SecurityQuoteFetcher {
    private final YahooSingleSecurityQuoteFetcher singleQuoteFetcher;
    YahooSecurityQuoteFetcher(YahooSingleSecurityQuoteFetcher singleQuoteFetcher) {
        this.singleQuoteFetcher = singleQuoteFetcher;
    }

    /**
     * @param httpClient must keep cookies, since Yahoo's crumb is bound to the cookie it sets
     */
    public YahooSecurityQuoteFetcher(HttpClient httpClient) {
        this(new YahooSingleSecurityQuoteFetcher(httpClient));
    }

    /**
     * Fetches the securities one after another.
     *
     * @return the errors on the left and the fetched metric values on the right, each in the order of the given
     * security ids
     */
    @Override
    public Pair<Map<String,ErrorResult<MetricValues>>,SequencedMap<String,MetricValues>> fetch(SequencedSet<String> securityIds, SequencedSet<QuoteMetric> quoteMetrics) {
        Map<String,ErrorResult<MetricValues>> errors = new HashMap<>();
        SequencedMap<String,MetricValues> metricValuesBySecurityId = new LinkedHashMap<>();
        for (String securityId : securityIds) {
            switch (singleQuoteFetcher.fetch(securityId, quoteMetrics)) {
                case Result.Success<MetricValues>(MetricValues metricValues) -> metricValuesBySecurityId.put(securityId, metricValues);
                case ErrorResult<MetricValues> error -> errors.put(securityId,error);
            }
        }
        return new Pair<>(Collections.unmodifiableMap(errors),Collections.unmodifiableSequencedMap(metricValuesBySecurityId));
    }
}
