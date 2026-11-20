package com.tecnoweb.correo.modules.reports.services;

import com.tecnoweb.correo.modules.metrics.services.MetricsService;
import com.tecnoweb.correo.modules.metrics.repositories.TicketStatsRepository;
import com.tecnoweb.correo.modules.metrics.services.StatsAccessGuard;
import com.tecnoweb.correo.modules.metrics.services.TicketMetrics;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * CU8 - reports and statistics: {@code REPORTE_TICKETS}: tickets grouped by status, priority, category or
 * technician, with resolved count and share. Internal roles only.
 */
public class ReportService {

    public static final String TICKETS_SIGNATURE =
            "REPORTE_TICKETS[] or REPORTE_TICKETS[agrupar: \"estado|prioridad|categoria|tecnico\", "
                    + "desde: \"yyyy-MM-dd\", hasta: \"yyyy-MM-dd\"]";

    private static final String GROUP_KEY = "agrupar";
    private static final String DEFAULT_GROUP = "estado";
    private static final String UNASSIGNED = "Sin asignar";
    private static final String NO_CATEGORY = "Sin categoria";
    private static final String[] TICKETS_HEADERS = {"Group", "Tickets", "Resolved", "Share"};

    private static final Map<String, Function<Ticket, List<String>>> GROUPERS = Map.of(
            "estado", ticket -> List.of(CommandInputValidator.nullSafe(ticket.getStatus())),
            "prioridad", ticket -> List.of(ticket.getPriority() == null ? "-" : ticket.getPriority().getName()),
            "categoria", ReportService::categoryNames,
            "tecnico", ticket -> List.of(technicianName(ticket)));

    private final TicketStatsRepository repository;
    private final StatsAccessGuard accessGuard;

    public ReportService() {
        this(new TicketStatsRepository());
    }

    public ReportService(TicketStatsRepository repository) {
        this.repository = repository;
        this.accessGuard = new StatsAccessGuard(repository);
    }

    /** Syntax check shared with the command analyzer. */
    public static void validateTicketsReport(CommandDTO command) {
        CommandInputValidator.rejectUnknownKeys(
                command, Set.of(GROUP_KEY, MetricsService.FROM_KEY, MetricsService.TO_KEY), TICKETS_SIGNATURE);
        MetricsService.validateDateWindow(command, TICKETS_SIGNATURE);
        resolveGroup(command);
    }

    public ResponseDTO tickets(CommandDTO command) {
        try {
            validateTicketsReport(command);
            String group = resolveGroup(command);
            accessGuard.requireInternal(command);

            List<Ticket> tickets = repository.findCreatedWithin(
                    CommandInputValidator.optionalDate(command, MetricsService.FROM_KEY, TICKETS_SIGNATURE),
                    CommandInputValidator.optionalDate(command, MetricsService.TO_KEY, TICKETS_SIGNATURE));
            return new ResponseDTO(
                    "Tickets by " + group, toTicketsTable(tickets, GROUPERS.get(group)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private static String resolveGroup(CommandDTO command) {
        String raw = CommandInputValidator.optionalString(command, GROUP_KEY, TICKETS_SIGNATURE);
        String group = raw == null ? DEFAULT_GROUP : raw.toLowerCase(Locale.ROOT);
        if (!GROUPERS.containsKey(group)) {
            throw new IllegalArgumentException(
                    "Parameter 'agrupar' must be one of estado, prioridad, categoria, tecnico, received '"
                            + raw + "'. Expected format: " + TICKETS_SIGNATURE);
        }
        return group;
    }

    private static String[][] toTicketsTable(List<Ticket> tickets, Function<Ticket, List<String>> grouper) {
        Map<String, List<Ticket>> groups = new LinkedHashMap<>();
        for (Ticket ticket : tickets) {
            for (String label : grouper.apply(ticket)) {
                groups.computeIfAbsent(label, key -> new ArrayList<>()).add(ticket);
            }
        }
        List<Map.Entry<String, List<Ticket>>> ordered = groups.entrySet().stream()
                .sorted(Map.Entry.<String, List<Ticket>>comparingByValue(Comparator.comparingInt(List::size))
                        .reversed())
                .toList();

        List<String[]> rows = new ArrayList<>();
        rows.add(TICKETS_HEADERS);
        for (Map.Entry<String, List<Ticket>> entry : ordered) {
            rows.add(new String[] {
                    entry.getKey(),
                    String.valueOf(entry.getValue().size()),
                    String.valueOf(TicketMetrics.mttrDurations(entry.getValue()).size()),
                    TicketMetrics.formatRate(entry.getValue().size(), tickets.size())
            });
        }
        return rows.toArray(new String[0][]);
    }

    private static List<String> categoryNames(Ticket ticket) {
        if (ticket.getCategories().isEmpty()) {
            return List.of(NO_CATEGORY);
        }
        return ticket.getCategories().stream().map(Category::getName).toList();
    }

    private static String technicianName(Ticket ticket) {
        User technician = ticket.getAssignedTechnician();
        if (technician == null) {
            return UNASSIGNED;
        }
        return (CommandInputValidator.nullSafe(technician.getName()) + " "
                + CommandInputValidator.nullSafe(technician.getLastName())).trim();
    }
}
