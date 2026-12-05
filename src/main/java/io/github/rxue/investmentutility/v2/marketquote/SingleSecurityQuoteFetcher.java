package io.github.rxue.investmentutility.v2.marketquote;


import io.github.rxue.investmentutility.v2.util.Result;

import java.util.SequencedMap;
import java.util.SequencedSet;

public interface SingleSecurityQuoteFetcher {
    Result<SequencedMap<QuoteMetric,Comparable<?>>> fetch(String securityId, SequencedSet<QuoteMetric> quoteMetrics);
}
