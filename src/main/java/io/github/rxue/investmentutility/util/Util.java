package io.github.rxue.investmentutility.util;

import io.github.rxue.investmentutility.vo.Metric;
import io.github.rxue.investmentutility.vo.MetricValues;

import java.util.*;

import static io.github.rxue.investmentutility.vo.MetricValues.comparatorBy;

public class Util {
    private Util() {}
    /**
     * Sorts metric values, e.g. the quotes of several securities, by the value of one metric. The sort is stable:
     * entries with equal values keep their order in the given map
     *
     * @param originalMetricValuesTable the metric values to sort, by security id
     * @param byMetric the metric whose values define the order
     * @return a new unmodifiable map with the same entries in ascending order of the metric's value, entries without
     * a value for the metric last
     */
    public static SequencedMap<String, MetricValues> sortMetricValueTable(SequencedMap<String,MetricValues> originalMetricValuesTable, Metric byMetric) {
        List<Map.Entry<String,MetricValues>> entries = new ArrayList<>(originalMetricValuesTable.entrySet());
        entries.sort(Map.Entry.comparingByValue(comparatorBy(byMetric)));
        SequencedMap<String,MetricValues> sorted = new LinkedHashMap<>();
        entries.forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        return Collections.unmodifiableSequencedMap(sorted);
    }
}
