package com.tecnoweb.correo.modules.metrics.services;

import com.tecnoweb.correo.modules.metrics.dto.DateRange;
import com.tecnoweb.correo.modules.metrics.dto.DurationStats;
import com.tecnoweb.correo.modules.metrics.repositories.TicketStatsRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * CU7 - support indicators: {@code METRICAS_FRT} and {@code METRICAS_MTTR}. Internal roles only; every command accepts an optional creation-date window.
 */
public class MetricsService {

    private static final String PARAMS = "[] or %s[desde: \"yyyy-MM-dd\", hasta: \"yyyy-MM-dd\"]";
    public static final String FRT_SIGNATURE = signature("METRICAS_FRT");
    public static final String MTTR_SIGNATURE = signature("METRICAS_MTTR");

    private static final Set<String> ALLOWED_KEYS = Set.of(DateRange.FROM_KEY, DateRange.TO_KEY);
    private static final String[] HEADERS = {"Metric", "Value"};

    private final TicketStatsRepository repository;
    private final StatsAccessGuard accessGuard;

    public MetricsService() {
        this(new TicketStatsRepository());
    }

    public MetricsService(TicketStatsRepository repository) {
        this.repository = repository;
        this.accessGuard = new StatsAccessGuard(repository);
    }

    /** Syntax check shared with the command analyzer. */
    public static DateRange validate(CommandDTO command, String signature) {
        CommandInputValidator.rejectUnknownKeys(command, ALLOWED_KEYS, signature);
        return DateRange.parse(command, signature);
    }

    public ResponseDTO frt(CommandDTO command) {
        return respond(command, FRT_SIGNATURE, "First Response Time (FRT)", MetricsService::frtRows);
    }

    public ResponseDTO mttr(CommandDTO command) {
        return respond(command, MTTR_SIGNATURE, "Mean Time To Resolution (MTTR)", MetricsService::mttrRows);
    }

    private ResponseDTO respond(
            CommandDTO command,
            String signature,
            String title,
            Function<List<Ticket>, List<String[]>> rowsBuilder) {
        try {
            DateRange range = validate(command, signature);
            accessGuard.requireInternal(command);

            List<Ticket> tickets = repository.findCreatedWithin(range);
            List<String[]> rows = new ArrayList<>();
            rows.add(HEADERS);
            rows.addAll(rowsBuilder.apply(tickets));
            return new ResponseDTO(title, rows.toArray(new String[0][]), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private static List<String[]> frtRows(List<Ticket> tickets) {
        DurationStats stats = TicketMetrics.frt(tickets);
        long total = tickets.size();
        return List.of(
                row("Tickets in period", total),
                row("With first response", stats.count()),
                row("Without response", total - stats.count()),
                row("Average FRT", format(stats.average(), stats)),
                row("Median FRT", format(stats.median(), stats)),
                row("Fastest response", format(stats.min(), stats)),
                row("Slowest response", format(stats.max(), stats)));
    }

    private static List<String[]> mttrRows(List<Ticket> tickets) {
        DurationStats stats = TicketMetrics.mttr(tickets);
        long total = tickets.size();
        return List.of(
                row("Tickets in period", total),
                row("Resolved", stats.count()),
                row("Unresolved", total - stats.count()),
                row("Average MTTR", format(stats.average(), stats)),
                row("Median MTTR", format(stats.median(), stats)),
                row("Fastest resolution", format(stats.min(), stats)),
                row("Slowest resolution", format(stats.max(), stats)));
    }

    private static String format(Duration duration, DurationStats stats) {
        return TicketMetrics.formatDuration(duration, stats.count());
    }

    private static String[] row(String metric, Object value) {
        return new String[] {metric, String.valueOf(value)};
    }

    private static String signature(String command) {
        return command + String.format(PARAMS, command);
    }
}
