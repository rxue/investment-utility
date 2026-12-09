package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.vo.MetricValues;
import io.github.rxue.investmentutility.vo.Pair;

import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;

public interface SecurityQuoteFetcher {
    Pair<Map<String, Failure<MetricValues>>,SequencedMap<String,MetricValues>> fetch(SequencedSet<String> securityIds, SequencedSet<QuoteMetric> quoteMetrics);
}
