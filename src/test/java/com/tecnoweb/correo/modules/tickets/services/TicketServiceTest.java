package com.tecnoweb.correo.modules.tickets.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.tickets.dto.CreateTicketDTO;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TicketServiceTest {

    @Test
    void createsTicketAssigningFirstMatchingDirectorAndValidRequesterRole() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = new TicketService(repository, smtpService);

        CreateTicketDTO firstDto = new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "No puedo ingresar a Moodle",
                "Al iniciar sesion muestra error 403 en la plataforma."
        );

        Ticket first = service.create(firstDto);

        assertEquals("TCK-00001", first.getCode());
        assertEquals("EN_ESPERA", first.getStatus());
        assertEquals("No puedo ingresar a Moodle", first.getSubject());
        assertEquals("Al iniciar sesion muestra error 403 en la plataforma.", first.getDescription());
        assertEquals(1L, first.getRequester().getId());
        assertEquals(2L, first.getAssignedTechnician().getId());
        assertEquals("DIRECTOR", first.getAssignedTechnician().getRole().getName());
        assertEquals(1L, first.getPriority().getId());
        assertEquals(2, first.getCategories().size());
        assertNotNull(first.getCreatedAt());
        assertNotNull(first.getUpdatedAt());
        assertNull(first.getRespondedAt());
        assertNull(first.getResolvedAt());
        assertNull(first.getClosedAt());
        assertEquals("<tck-00001.test-id@mail.test>", first.getEmailThread());

        assertEquals("docente@uagrm.edu.bo", smtpService.lastRecipient);
        assertEquals("TCK-00001", smtpService.lastTicketCode);
        assertEquals("No puedo ingresar a Moodle", smtpService.lastTicketSubject);

        // Solicitante ESTUDIANTE y VISITANTE tambien permitidos
        Ticket second = service.create(new CreateTicketDTO(
                3L,
                null,
                1L,
                List.of(1L),
                "Error al subir examen",
                "El archivo PDF excede el limite."
        ));
        assertEquals("TCK-00002", second.getCode());

        Ticket third = service.create(new CreateTicketDTO(
                4L,
                null,
                1L,
                List.of(2L),
                "Consulta de acceso",
                "No puedo registrarme como visitante."
        ));
        assertEquals("TCK-00003", third.getCode());
    }

    @Test
    void rejectsDisallowedRequesterRoleAndMissingMatchingDirector() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = new TicketService(repository, smtpService);

        // Usuario 5 tiene rol TECNICO, no permitido como solicitante
        IllegalArgumentException badRole = assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(5L, null, 1L, List.of(1L), "Asunto", "Descripcion")));
        assertTrue(badRole.getMessage().contains("DOCENTE"));

        // Prioridad 2 no tiene ningun DIRECTOR asignado
        IllegalArgumentException noDirector = assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 2L, List.of(1L), "Asunto", "Descripcion")));
        assertTrue(noDirector.getMessage().contains("No active DIRECTOR"));
    }

    @Test
    void validatesAllRequiredFieldsInCreateTicketDto() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = new TicketService(repository, smtpService);

        assertThrows(IllegalArgumentException.class, () -> service.create(null));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(null, null, 1L, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, -5L, 1L, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, null, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(1L), "   ", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(1L), "Asunto", "")));
    }

    @Test
    void listsTicketsViaListTicketCommandWithAllExpectedColumns() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = new TicketService(repository, smtpService);

        ticketService.create(new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "Acceso bloqueado",
                "Problema interno detallado"
        ));

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null
        );

        ResponseDTO response = analyzer.dispatch(Lexer.parse("LIST_TICKET[]"));
        assertNull(response.getError());
        assertEquals("Tickets", response.getTitle());
        assertEquals(2, response.getData().length);

        String[] headers = response.getData()[0];
        assertEquals(11, headers.length);
        assertEquals("Codigo", headers[0]);
        assertEquals("Solicitante", headers[1]);
        assertEquals("Tecnico", headers[2]);
        assertEquals("Prioridad", headers[3]);
        assertEquals("Categorias", headers[4]);
        assertEquals("Asunto", headers[5]);
        assertEquals("Estado", headers[6]);
        assertEquals("Fecha Creacion", headers[7]);
        assertEquals("Fecha Respuesta", headers[8]);
        assertEquals("Fecha Cierre", headers[9]);
        assertEquals("Fecha Resuelto", headers[10]);

        String[] row = response.getData()[1];
        assertEquals("TCK-00001", row[0]);
        assertEquals("Ana Perez", row[1]);
        assertEquals("Carlos Rojas", row[2]);
        assertEquals("Alta", row[3]);
        assertEquals("Acceso Moodle, Examenes", row[4]);
        assertEquals("Acceso bloqueado", row[5]);
        assertEquals("EN_ESPERA", row[6]);
        assertTrue(!row[7].isEmpty());
        assertEquals("", row[8]);
        assertEquals("", row[9]);
        assertEquals("", row[10]);

        ResponseDTO invalidParam = analyzer.dispatch(Lexer.parse("LIST_TICKET[id=1]"));
        assertNotNull(invalidParam.getError());
        assertTrue(invalidParam.getError().contains("Unknown parameter 'id'"));
    }

    private static final class RecordingSmtpService extends SMTPService {
        private String lastRecipient;
        private String lastTicketCode;
        private String lastTicketSubject;

        private RecordingSmtpService() {
            super(new TestMailCredentials());
        }

        @Override
        public String sendTicketThreadOpened(String recipientEmail, String ticketCode, String ticketSubject) {
            this.lastRecipient = recipientEmail;
            this.lastTicketCode = ticketCode;
            this.lastTicketSubject = ticketSubject;
            return "<" + ticketCode.toLowerCase() + ".test-id@mail.test>";
        }
    }

    private static final class TestMailCredentials extends MailCredentials {
        @Override
        public String getMailHost() {
            return "mail.test";
        }
    }

    private static final class InMemoryTicketRepository extends TicketRepository {
        private final Map<Long, User> users = new LinkedHashMap<>();
        private final Map<Long, Priority> priorities = new LinkedHashMap<>();
        private final Map<Long, Category> categories = new LinkedHashMap<>();
        private final List<Ticket> tickets = new ArrayList<>();
        private long sequence = 1L;

        private InMemoryTicketRepository() {
            super(() -> null);
            Role docenteRole = role(1L, "DOCENTE");
            Role directorRole = role(2L, "DIRECTOR");
            Role estudianteRole = role(3L, "ESTUDIANTE");
            Role visitanteRole = role(4L, "VISITANTE");
            Role tecnicoRole = role(5L, "TECNICO");

            Priority pAlta = priority(1L, "Alta", "ALTA");
            Priority pBaja = priority(2L, "Baja", "BAJA");
            priorities.put(1L, pAlta);
            priorities.put(2L, pBaja);

            Category cat1 = category(1L, "Acceso Moodle");
            Category cat2 = category(2L, "Examenes");
            categories.put(1L, cat1);
            categories.put(2L, cat2);

            User requesterDocente = user(1L, "Ana", "Perez", "docente@uagrm.edu.bo", docenteRole);
            User director = user(2L, "Carlos", "Rojas", "director@uagrm.edu.bo", directorRole);
            director.setPriorities(new LinkedHashSet<>(List.of(pAlta)));
            director.setCategories(new LinkedHashSet<>(List.of(cat1, cat2)));

            User requesterEstudiante = user(3L, "Luis", "Gomez", "estudiante@uagrm.edu.bo", estudianteRole);
            User requesterVisitante = user(4L, "Marta", "Dias", "visitante@gmail.com", visitanteRole);
            User technician = user(5L, "Pedro", "Tec", "pedro@uagrm.edu.bo", tecnicoRole);

            users.put(1L, requesterDocente);
            users.put(2L, director);
            users.put(3L, requesterEstudiante);
            users.put(4L, requesterVisitante);
            users.put(5L, technician);
        }

        private Role role(Long id, String name) {
            Role role = new Role();
            role.setId(id);
            role.setName(name);
            return role;
        }

        private Priority priority(Long id, String name, String code) {
            Priority p = new Priority();
            p.setId(id);
            p.setName(name);
            p.setCode(code);
            p.setActive(Boolean.TRUE);
            return p;
        }

        private Category category(Long id, String name) {
            Category c = new Category();
            c.setId(id);
            c.setName(name);
            c.setActive(Boolean.TRUE);
            return c;
        }

        private User user(Long id, String name, String lastName, String email, Role role) {
            User u = new User();
            u.setId(id);
            u.setName(name);
            u.setLastName(lastName);
            u.setEmail(email);
            u.setRole(role);
            u.setActive(Boolean.TRUE);
            return u;
        }

        @Override
        public List<Ticket> findAllWithDetails() {
            return new ArrayList<>(tickets);
        }

        @Override
        public List<User> findActiveDirectorsWithCompetencies() {
            return users.values().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getActive()))
                    .filter(u -> u.getRole() != null && "DIRECTOR".equalsIgnoreCase(u.getRole().getName()))
                    .toList();
        }

        @Override
        public int findNextCorrelative() {
            int max = 0;
            for (Ticket t : tickets) {
                if (t.getCode() != null && t.getCode().startsWith("TCK-")) {
                    int n = Integer.parseInt(t.getCode().substring(4));
                    if (n > max) {
                        max = n;
                    }
                }
            }
            return max + 1;
        }

        @Override
        public Optional<User> findUserById(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Optional<Priority> findPriorityById(Long id) {
            return Optional.ofNullable(priorities.get(id));
        }

        @Override
        public List<Category> findCategoriesByIds(List<Long> ids) {
            List<Category> result = new ArrayList<>();
            for (Long id : ids) {
                if (categories.containsKey(id)) {
                    result.add(categories.get(id));
                }
            }
            return result;
        }

        @Override
        public Ticket create(Ticket ticket) {
            LocalDateTime now = LocalDateTime.now();
            ticket.setId(sequence++);
            ticket.setCreatedAt(now);
            ticket.setUpdatedAt(now);
            tickets.add(ticket);
            return ticket;
        }

        @Override
        public Optional<Ticket> updateEmailThread(Long ticketId, String emailThread) {
            for (Ticket t : tickets) {
                if (t.getId().equals(ticketId)) {
                    t.setEmailThread(emailThread);
                    return Optional.of(t);
                }
            }
            return Optional.empty();
        }
    }
}
