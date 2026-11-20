package com.tecnoweb.correo.modules.metrics.services;

import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Pure calculations of the support indicators: FRT (first response time) and MTTR (mean time to
 * resolution).
 */
public final class TicketMetrics {

    private TicketMetrics() {
    }

    public static Optional<Duration> firstResponseTime(Ticket ticket) {
        return between(ticket.getCreatedAt(), ticket.getRespondedAt());
    }

    /** Time until the ticket was resolved; a ticket closed without resolving counts by its closing date. */
    public static Optional<Duration> resolutionTime(Ticket ticket) {
        LocalDateTime end = ticket.getResolvedAt() != null ? ticket.getResolvedAt() : ticket.getClosedAt();
        return between(ticket.getCreatedAt(), end);
    }

    public static List<Duration> frtDurations(List<Ticket> tickets) {
        return tickets.stream().map(TicketMetrics::firstResponseTime).flatMap(Optional::stream).toList();
    }

    public static List<Duration> mttrDurations(List<Ticket> tickets) {
        return tickets.stream().map(TicketMetrics::resolutionTime).flatMap(Optional::stream).toList();
    }

    /** Average of the durations, or {@code null} when there are none. */
    public static Duration average(List<Duration> durations) {
        if (durations.isEmpty()) {
            return null;
        }
        long totalSeconds = durations.stream().mapToLong(Duration::getSeconds).sum();
        return Duration.ofSeconds(totalSeconds / durations.size());
    }

    /** Median of the durations, or {@code null} when there are none. */
    public static Duration median(List<Duration> durations) {
        if (durations.isEmpty()) {
            return null;
        }
        List<Duration> sorted = durations.stream().sorted().toList();
        int middle = sorted.size() / 2;
        return sorted.size() % 2 == 1
                ? sorted.get(middle)
                : sorted.get(middle - 1).plus(sorted.get(middle)).dividedBy(2);
    }

    public static Duration min(List<Duration> durations) {
        return durations.stream().min(Comparator.naturalOrder()).orElse(null);
    }

    public static Duration max(List<Duration> durations) {
        return durations.stream().max(Comparator.naturalOrder()).orElse(null);
    }

    /** {@code "2h 5m"} / {@code "45m"}, or {@code "-"} when there is no value. */
    public static String formatDuration(Duration duration) {
        if (duration == null) {
            return "-";
        }
        long totalMinutes = duration.toMinutes();
        return totalMinutes < 60 ? totalMinutes + "m" : totalMinutes / 60 + "h " + totalMinutes % 60 + "m";
    }

    public static String formatRate(long part, long total) {
        double rate = total == 0 ? 0.0 : part * 100.0 / total;
        return String.format(Locale.ROOT, "%.1f%%", rate);
    }

    private static Optional<Duration> between(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(start, end));
    }
}
