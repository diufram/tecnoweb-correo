package com.tecnoweb.correo.modules.metrics.services;

import com.tecnoweb.correo.modules.metrics.repositories.TicketStatsRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import java.time.Duration;
import java.time.LocalDate;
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

    public static final String FROM_KEY = "desde";
    public static final String TO_KEY = "hasta";
    private static final Set<String> ALLOWED_KEYS = Set.of(FROM_KEY, TO_KEY);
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
    public static void validate(CommandDTO command, String signature) {
        CommandInputValidator.rejectUnknownKeys(command, ALLOWED_KEYS, signature);
        validateDateWindow(command, signature);
    }

    /** Checks the optional {@code desde}/{@code hasta} dates: valid format and {@code desde <= hasta}. */
    public static void validateDateWindow(CommandDTO command, String signature) {
        LocalDate from = CommandInputValidator.optionalDate(command, FROM_KEY, signature);
        LocalDate to = CommandInputValidator.optionalDate(command, TO_KEY, signature);
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "Parameter 'desde' cannot be after 'hasta'. Expected format: " + signature);
        }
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
            validate(command, signature);
            accessGuard.requireInternal(command);

            List<Ticket> tickets = repository.findCreatedWithin(
                    CommandInputValidator.optionalDate(command, FROM_KEY, signature),
                    CommandInputValidator.optionalDate(command, TO_KEY, signature));
            List<String[]> rows = new ArrayList<>();
            rows.add(HEADERS);
            rows.addAll(rowsBuilder.apply(tickets));
            return new ResponseDTO(title, rows.toArray(new String[0][]), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private static List<String[]> frtRows(List<Ticket> tickets) {
        List<Duration> frt = TicketMetrics.frtDurations(tickets);
        return List.of(
                row("Tickets in period", tickets.size()),
                row("With first response", frt.size()),
                row("Without response", tickets.size() - frt.size()),
                row("Average FRT", TicketMetrics.formatDuration(TicketMetrics.average(frt))),
                row("Median FRT", TicketMetrics.formatDuration(TicketMetrics.median(frt))),
                row("Fastest response", TicketMetrics.formatDuration(TicketMetrics.min(frt))),
                row("Slowest response", TicketMetrics.formatDuration(TicketMetrics.max(frt))));
    }

    private static List<String[]> mttrRows(List<Ticket> tickets) {
        List<Duration> mttr = TicketMetrics.mttrDurations(tickets);
        return List.of(
                row("Tickets in period", tickets.size()),
                row("Resolved", mttr.size()),
                row("Unresolved", tickets.size() - mttr.size()),
                row("Average MTTR", TicketMetrics.formatDuration(TicketMetrics.average(mttr))),
                row("Median MTTR", TicketMetrics.formatDuration(TicketMetrics.median(mttr))),
                row("Fastest resolution", TicketMetrics.formatDuration(TicketMetrics.min(mttr))),
                row("Slowest resolution", TicketMetrics.formatDuration(TicketMetrics.max(mttr))));
    }

    private static String[] row(String metric, Object value) {
        return new String[] {metric, String.valueOf(value)};
    }

    private static String signature(String command) {
        return command + String.format(PARAMS, command);
    }
}
