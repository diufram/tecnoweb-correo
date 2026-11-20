package com.tecnoweb.correo.modules.reports.services;

import static com.tecnoweb.correo.modules.metrics.services.MetricsServiceTest.DIRECTOR_EMAIL;
import static com.tecnoweb.correo.modules.metrics.services.MetricsServiceTest.STUDENT_EMAIL;
import static com.tecnoweb.correo.modules.metrics.services.MetricsServiceTest.command;
import static com.tecnoweb.correo.modules.metrics.services.MetricsServiceTest.ticket;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.metrics.services.MetricsServiceTest.InMemoryStatsRepository;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportServiceTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 10, 8, 0);

    private ReportService service;

    @BeforeEach
    void setUp() {
        User carlos = technician("Carlos", "Rojas");
        Ticket first = ticket(1L, BASE, BASE.plusMinutes(30), BASE.plusHours(3), null, 4);
        first.setAssignedTechnician(carlos);
        first.setCategories(Set.of(category("Acceso")));
        Ticket second = ticket(2L, BASE, BASE.plusMinutes(90), BASE.plusHours(6), null, 4);
        second.setAssignedTechnician(carlos);
        second.setCategories(Set.of(category("Acceso")));
        Ticket third = ticket(3L, BASE, null, null, null, 4);
        service = new ReportService(new InMemoryStatsRepository(List.of(first, second, third)));
    }

    @Test
    void groupsTicketsByStatusByDefault() {
        ResponseDTO response = service.tickets(command("REPORTE_TICKETS[]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertArrayEquals(new String[] {"EN_ESPERA", "3", "2", "100.0%"}, response.getData()[1]);
    }

    @Test
    void groupsTicketsByCategoryAndCountsUncategorized() {
        ResponseDTO response = service.tickets(command("REPORTE_TICKETS[agrupar=\"categoria\"]", DIRECTOR_EMAIL));

        assertArrayEquals(new String[] {"Acceso", "2", "2", "66.7%"}, response.getData()[1]);
        assertArrayEquals(new String[] {"Sin categoria", "1", "0", "33.3%"}, response.getData()[2]);
    }

    @Test
    void rejectsUnknownGroupingAndNonInternalRoles() {
        assertTrue(service.tickets(command("REPORTE_TICKETS[agrupar=\"color\"]", DIRECTOR_EMAIL))
                .getError().contains("estado, prioridad, categoria, tecnico"));
        assertNotNull(service.tickets(command("REPORTE_TICKETS[]", STUDENT_EMAIL)).getError());
    }

    private static User technician(String name, String lastName) {
        User user = new User();
        user.setName(name);
        user.setLastName(lastName);
        return user;
    }

    private static Category category(String name) {
        Category category = new Category();
        category.setName(name);
        return category;
    }
}
