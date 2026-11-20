package com.tecnoweb.correo.modules.metrics.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.metrics.dto.DateRange;
import com.tecnoweb.correo.modules.metrics.repositories.TicketStatsRepository;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class MetricsServiceTest {

    public static final String DIRECTOR_EMAIL = "director@uagrm.edu.bo";
    public static final String STUDENT_EMAIL = "ana@uagrm.edu.bo";
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 10, 8, 0);

    private InMemoryStatsRepository repository;
    private MetricsService service;

    @BeforeEach
    void setUp() {
        // SLA 4h. T1: FRT 30m, resolved in 3h (within). T2: FRT 90m, resolved in 6h (out). T3: no response, open.
        repository = new InMemoryStatsRepository(List.of(
                ticket(1L, BASE, BASE.plusMinutes(30), BASE.plusHours(3), null, 4),
                ticket(2L, BASE.plusDays(1), BASE.plusDays(1).plusMinutes(90), BASE.plusDays(1).plusHours(6), null, 4),
                ticket(3L, BASE.plusDays(2), null, null, null, 4)));
        service = new MetricsService(repository);
    }

    @Test
    void frtReportsAverageMedianAndTicketsWithoutResponse() {
        ResponseDTO response = service.frt(command("METRICAS_FRT[]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertEquals("3", value(response, "Tickets in period"));
        assertEquals("2", value(response, "With first response"));
        assertEquals("1", value(response, "Without response"));
        assertEquals("1h 0m", value(response, "Average FRT"));
        assertEquals("1h 0m", value(response, "Median FRT"));
        assertEquals("30m", value(response, "Fastest response"));
        assertEquals("1h 30m", value(response, "Slowest response"));
    }

    @Test
    void mttrCountsResolvedTicketsOnly() {
        ResponseDTO response = service.mttr(command("METRICAS_MTTR[]", DIRECTOR_EMAIL));

        assertEquals("2", value(response, "Resolved"));
        assertEquals("1", value(response, "Unresolved"));
        assertEquals("4h 30m", value(response, "Average MTTR"));
    }

    @Test
    void mttrUsesClosingDateWhenTicketWasClosedWithoutResolving() {
        repository.tickets = List.of(ticket(1L, BASE, null, null, BASE.plusHours(2), 4));

        ResponseDTO response = service.mttr(command("METRICAS_MTTR[]", DIRECTOR_EMAIL));

        assertEquals("2h 0m", value(response, "Average MTTR"));
    }

    @Test
    void emptyPeriodShowsDashesInsteadOfFailing() {
        repository.tickets = List.of();

        ResponseDTO response = service.frt(command("METRICAS_FRT[]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertEquals("-", value(response, "Average FRT"));
    }

    @Test
    void passesTheDateWindowToTheRepository() {
        service.frt(command("METRICAS_FRT[desde=\"2026-01-01\", hasta=\"2026-01-31\"]", DIRECTOR_EMAIL));

        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), repository.lastRange.from());
        assertEquals(LocalDateTime.of(2026, 2, 1, 0, 0), repository.lastRange.toExclusive());
    }

    @Test
    void rejectsNonInternalRoles() {
        ResponseDTO response = service.frt(command("METRICAS_FRT[]", STUDENT_EMAIL));

        assertNotNull(response.getError());
        assertTrue(response.getError().contains("internal"));
    }

    @Test
    void rejectsInvalidDatesAndInvertedRanges() {
        assertTrue(service.frt(command("METRICAS_FRT[desde=\"10/01/2026\"]", DIRECTOR_EMAIL))
                .getError().contains("yyyy-MM-dd"));
        assertTrue(service.frt(command("METRICAS_FRT[desde=\"2026-02-01\", hasta=\"2026-01-01\"]", DIRECTOR_EMAIL))
                .getError().contains("cannot be after"));
        assertNotNull(service.frt(command("METRICAS_FRT[mes=1]", DIRECTOR_EMAIL)).getError());
    }

    public static CommandDTO command(String subject, String sender) {
        return Lexer.parse(subject).withSender(sender);
    }

    public static String value(ResponseDTO response, String metric) {
        for (String[] row : response.getData()) {
            if (row[0].equals(metric)) {
                return row[1];
            }
        }
        throw new AssertionError("Metric not found: " + metric);
    }

    public static Ticket ticket(
            Long id,
            LocalDateTime createdAt,
            LocalDateTime respondedAt,
            LocalDateTime resolvedAt,
            LocalDateTime closedAt,
            Integer slaHours) {
        Priority priority = new Priority();
        priority.setName("Alta");
        priority.setSlaResolutionHours(slaHours);
        Ticket ticket = new Ticket();
        ticket.setId(id);
        ticket.setCode(String.format("TCK-%05d", id));
        ticket.setStatus("EN_ESPERA");
        ticket.setCreatedAt(createdAt);
        ticket.setRespondedAt(respondedAt);
        ticket.setResolvedAt(resolvedAt);
        ticket.setClosedAt(closedAt);
        ticket.setPriority(priority);
        return ticket;
    }

    public static final class InMemoryStatsRepository extends TicketStatsRepository {
        List<Ticket> tickets;
        DateRange lastRange;

        public InMemoryStatsRepository(List<Ticket> tickets) {
            super(() -> null);
            this.tickets = tickets;
        }

        @Override
        public List<Ticket> findCreatedWithin(DateRange range) {
            lastRange = range;
            return tickets;
        }

        @Override
        public Optional<User> findActiveUserWithRole(String email) {
            boolean internal = DIRECTOR_EMAIL.equalsIgnoreCase(email);
            if (!internal && !STUDENT_EMAIL.equalsIgnoreCase(email)) {
                return Optional.empty();
            }
            Role role = new Role();
            role.setInternal(internal);
            User user = new User();
            user.setEmail(email);
            user.setRole(role);
            return Optional.of(user);
        }
    }
}
