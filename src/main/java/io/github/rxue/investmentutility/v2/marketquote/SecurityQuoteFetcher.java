package io.github.rxue.investmentutility.v2.marketquote;

import io.github.rxue.investmentutility.v2.util.ErrorResult;
import io.github.rxue.investmentutility.v2.vo.MetricValues;
import io.github.rxue.investmentutility.v2.vo.Pair;

import java.util.List;
import java.util.SequencedSet;

public interface SecurityQuoteFetcher {
    Pair<List<ErrorResult<MetricValues>>,List<MetricValues>> fetch(SequencedSet<String> securityIds, SequencedSet<QuoteMetric> quoteMetrics);
}
