package com.emergency.dispatch.sim;

import java.util.Collection;

/**
 * Percentiles with linear interpolation: sort the n values, take position (n - 1) x p counted from 0, and
 * if it falls between two values, go that far from the lower to the higher one. Same as PERCENTILE.INC in Excel.
 *
 * @param median NaN if there are no values
 * @param p90    90% of the values are at or below this
 */
record Percentiles(double median, double p90) {

    static Percentiles of(Collection<Double> values) {
        double[] sorted = values.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        return new Percentiles(percentile(sorted, 0.5), percentile(sorted, 0.9));
    }

    static double percentile(double[] sorted, double p) {
        if (sorted.length == 0) {
            return Double.NaN;
        }
        double position = (sorted.length - 1) * p;
        int low = (int) position;
        int high = Math.min(low + 1, sorted.length - 1);
        return sorted[low] + (position - low) * (sorted[high] - sorted[low]);
    }
}
