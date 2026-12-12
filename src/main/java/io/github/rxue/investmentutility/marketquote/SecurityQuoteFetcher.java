package io.github.rxue.investmentutility.marketquote;

import io.github.rxue.investmentutility.util.Failure;
import io.github.rxue.investmentutility.util.MetricValueTable;
import io.github.rxue.investmentutility.vo.Pair;

import java.util.Map;
import java.util.SequencedSet;

public interface SecurityQuoteFetcher {
    Pair<Map<String,Failure<Comparable<?>[]>>, MetricValueTable> fetch(SequencedSet<String> securityIds, SequencedSet<QuoteMetric> quoteMetrics);
}
