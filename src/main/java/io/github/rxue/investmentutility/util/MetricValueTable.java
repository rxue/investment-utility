package io.github.rxue.investmentutility.util;

import io.github.rxue.investmentutility.vo.Metric;
import io.github.rxue.investmentutility.vo.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;
import java.util.SequencedSet;

public final class MetricValueTable {
    private final List<Metric> metrics;
    private final List<Pair<String,Comparable<?>[]>> values;

    private MetricValueTable(List<Metric> metrics, List<Pair<String,Comparable<?>[]>> values) {
        this.metrics = metrics;
        this.values = values;
    }

    public Comparable<?> sum(Metric metric) {
        throw new UnsupportedOperationException();
    }

    /**
     * @return the table's metrics, i.e. its columns, in column order; unmodifiable
     */
    public SequencedSet<Metric> metrics() {
        return Collections.unmodifiableSequencedSet(new LinkedHashSet<>(metrics));
    }

    /**
     * @return the rows in row order, each a pair of the security id and its values, one value per metric in the
     * order of {@link #metrics()}, {@code null} where a value is missing; the arrays are copies, so changing them
     * does not change this table
     */
    public List<Pair<String,Comparable<?>[]>> valueRows() {
        return values.stream()
                .map(row -> new Pair<>(row.left(), row.right().clone()))
                .toList();
    }
    /**
     * Sorts the rows by the value of one metric. The sort is stable: rows with equal values keep their order.
     *
     * @param metric the metric whose values define the order
     * @return a new table with the same rows in ascending order of the metric's value, rows without a value last
     */
    @SuppressWarnings("unchecked")
    public MetricValueTable sortBy(Metric metric) {
        int columnIndex = columnIndexOf(metrics, metric);
        Comparator<Pair<String, Comparable<?>[]>> byColumn = Comparator.comparing(
                row -> (Comparable<Object>) row.right()[columnIndex],
                Comparator.nullsLast(Comparator.naturalOrder()));
        List<Pair<String, Comparable<?>[]>> sorted = new ArrayList<>(values);
        sorted.sort(byColumn);
        return new MetricValueTable(metrics, List.copyOf(sorted));
    }

    private static int columnIndexOf(List<Metric> metrics, Metric metric) {
        Objects.requireNonNull(metric, "metric must not be null");
        int columnIndex = metrics.indexOf(metric);
        if (columnIndex < 0) {
            throw new IllegalArgumentException("Unknown metric " + metric.label() + ", expected one of " + metrics);
        }
        return columnIndex;
    }
    public static class Builder {
        private final List<Metric> metrics;
        private final SequencedMap<String, Comparable<?>[]> rows = new LinkedHashMap<>();

        public Builder(SequencedSet<? extends Metric> metrics) {
            Objects.requireNonNull(metrics, "metrics must not be null");
            if (metrics.isEmpty()) {
                throw new IllegalArgumentException("metrics must not be empty");
            }
            this.metrics = List.copyOf(metrics);
        }

        /**
         * Sets the value of the given metric for the given security. Rows keep the order in which
         * securities are first added; a metric never added for a security stays {@code null}.
         *
         * @param value the value, or {@code null} if it is missing: the security still gets a row
         */
        public Builder add(String securityId, Metric metric, Comparable<?> value) {
            Objects.requireNonNull(securityId, "securityId must not be null");
            int columnIndex = columnIndexOf(metrics, metric);
            Comparable<?>[] row = rows.computeIfAbsent(securityId, id -> new Comparable<?>[metrics.size()]);
            row[columnIndex] = value;
            return this;
        }

        public MetricValueTable build() {
            List<Pair<String, Comparable<?>[]>> values = new ArrayList<>(rows.size());
            for (Map.Entry<String, Comparable<?>[]> row : rows.entrySet()) {
                values.add(new Pair<>(row.getKey(), row.getValue().clone()));
            }
            return new MetricValueTable(metrics, List.copyOf(values));
        }
    }
}
