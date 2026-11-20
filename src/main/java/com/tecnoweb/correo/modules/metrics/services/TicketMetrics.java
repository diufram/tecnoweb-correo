package com.tecnoweb.correo.modules.metrics.services;

import com.tecnoweb.correo.modules.metrics.dto.DurationStats;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import java.time.Duration;
import java.time.LocalDateTime;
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

    public static DurationStats frt(List<Ticket> tickets) {
        return DurationStats.of(tickets.stream()
                .map(TicketMetrics::firstResponseTime)
                .flatMap(Optional::stream)
                .toList());
    }

    public static DurationStats mttr(List<Ticket> tickets) {
        return DurationStats.of(tickets.stream()
                .map(TicketMetrics::resolutionTime)
                .flatMap(Optional::stream)
                .toList());
    }

    public static String formatDuration(Duration duration, long sampleCount) {
        if (sampleCount == 0) {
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
