package io.github.rxue.investmentutility.v2.marketquote;

import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.vo.MetricValues;
import io.github.rxue.investmentutility.v2.vo.Pair;

import java.util.Map;
import java.util.SequencedMap;
import java.util.SequencedSet;

public interface SecurityQuoteFetcher {
    Pair<Map<String,ErrorResult<MetricValues>>,SequencedMap<String,MetricValues>> fetch(SequencedSet<String> securityIds, SequencedSet<QuoteMetric> quoteMetrics);
}
