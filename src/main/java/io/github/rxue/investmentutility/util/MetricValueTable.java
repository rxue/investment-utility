package io.github.rxue.investmentutility.util;

import io.github.rxue.investmentutility.vo.Metric;
import io.github.rxue.investmentutility.vo.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedMap;
import java.util.SequencedSet;

public final class MetricValueTable {
    private final List<Metric> metrics;
    private final SequencedMap<String,Comparable<?>[]> rows;

    /**
     * @param rows taken over as is: the caller must not keep a reference to it or to its arrays
     */
    private MetricValueTable(List<Metric> metrics, SequencedMap<String,Comparable<?>[]> rows) {
        this.metrics = metrics;
        this.rows = Collections.unmodifiableSequencedMap(rows);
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
     * @return the security ids, i.e. the table's rows, in row order; unmodifiable
     */
    public SequencedSet<String> securityIds() {
        return rows.sequencedKeySet();
    }

    /**
     * @return the value of the given metric for the given security, or {@code null} if it is missing
     * @throws IllegalArgumentException if the table has no row for the security or no column for the metric
     */
    public Comparable<?> valueOf(String securityId, Metric metric) {
        Objects.requireNonNull(securityId, "securityId must not be null");
        int columnIndex = columnIndexOf(metrics, metric);
        Comparable<?>[] row = rows.get(securityId);
        if (row == null) {
            throw new IllegalArgumentException("Unknown security " + securityId + ", expected one of " + rows.keySet());
        }
        return row[columnIndex];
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
        Comparator<Map.Entry<String, Comparable<?>[]>> byColumn = Comparator.comparing(
                row -> (Comparable<Object>) row.getValue()[columnIndex],
                Comparator.nullsLast(Comparator.naturalOrder()));
        List<Map.Entry<String, Comparable<?>[]>> sorted = new ArrayList<>(rows.entrySet());
        sorted.sort(byColumn);
        SequencedMap<String, Comparable<?>[]> sortedRows = new LinkedHashMap<>();
        for (Map.Entry<String, Comparable<?>[]> row : sorted) {
            sortedRows.put(row.getKey(), row.getValue());
        }
        // the arrays are never changed after build, so the new table can share them
        return new MetricValueTable(metrics, sortedRows);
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
        private final SequencedMap<String,Comparable<?>[]> rows = new LinkedHashMap<>();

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

        /**
         * @return a table with copies of the rows added so far: adding more afterwards does not change it
         */
        public MetricValueTable build() {
            SequencedMap<String, Comparable<?>[]> copy = new LinkedHashMap<>();
            for (Map.Entry<String, Comparable<?>[]> row : rows.entrySet()) {
                copy.put(row.getKey(), row.getValue().clone());
            }
            return new MetricValueTable(metrics, copy);
        }
    }
}
