package com.tecnoweb.correo.modules.metrics.dto;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;

/**
 * Descriptive statistics of a set of durations. All durations are zero when {@code count} is 0.
 */
public record DurationStats(long count, Duration average, Duration median, Duration min, Duration max) {

    public static DurationStats of(List<Duration> durations) {
        if (durations.isEmpty()) {
            return new DurationStats(0, Duration.ZERO, Duration.ZERO, Duration.ZERO, Duration.ZERO);
        }
        List<Duration> sorted = durations.stream().sorted(Comparator.naturalOrder()).toList();
        long totalSeconds = sorted.stream().mapToLong(Duration::getSeconds).sum();
        return new DurationStats(
                sorted.size(),
                Duration.ofSeconds(totalSeconds / sorted.size()),
                median(sorted),
                sorted.get(0),
                sorted.get(sorted.size() - 1));
    }

    private static Duration median(List<Duration> sorted) {
        int middle = sorted.size() / 2;
        if (sorted.size() % 2 == 1) {
            return sorted.get(middle);
        }
        return sorted.get(middle - 1).plus(sorted.get(middle)).dividedBy(2);
    }
}
