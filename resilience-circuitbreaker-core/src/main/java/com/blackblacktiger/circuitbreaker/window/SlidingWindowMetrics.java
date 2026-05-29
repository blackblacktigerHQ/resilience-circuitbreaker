package com.blackblacktiger.circuitbreaker.window;

/**
 * Aggregated call statistics derived from a {@link SlidingWindowSnapshot}.
 */
public record SlidingWindowMetrics(
        long totalCalls,
        long successCalls,
        long failureCalls,
        long slowCalls,
        double failureRatePercentage,
        double slowCallRatePercentage) {

    public static SlidingWindowMetrics empty() {
        return new SlidingWindowMetrics(0, 0, 0, 0, 0.0, 0.0);
    }

    private static double ratePercent(long numerator, long denominator) {
        if (denominator == 0) {
            return 0.0;
        }
        return (numerator * 100.0) / denominator;
    }

    public static double ratePercentage(long numerator, long denominator) {
        return ratePercent(numerator, denominator);
    }

    static SlidingWindowMetrics fromCounts(long successCalls, long failureCalls, long slowCalls) {
        long totalCalls = successCalls + failureCalls;
        return new SlidingWindowMetrics(
                totalCalls,
                successCalls,
                failureCalls,
                slowCalls,
                ratePercent(failureCalls, totalCalls),
                ratePercent(slowCalls, totalCalls));
    }
}
