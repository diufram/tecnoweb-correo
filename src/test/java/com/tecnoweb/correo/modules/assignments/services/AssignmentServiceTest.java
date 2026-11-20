package com.tecnoweb.correo.modules.assignments.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.assignments.repositories.AssignmentRepository;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.faq.services.BotService;
import com.tecnoweb.correo.modules.faq.services.FaqService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.tickets.services.TicketService;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Assignment;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.db.models.UserAssignment;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AssignmentServiceTest {

    @Test
    void technicianRequestAndDirectorApprovalUpdatesTicketAndNotifies() {
        TestFixture fixture = new TestFixture();

        // 1. TECNICO asignado (pedro, id=2) solicita reasignar ticket 1 a sofia (id=3)
        ResponseDTO reqResp = fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Requiere especialista en redes\"]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNull(reqResp.getError());
        assertEquals("Solicitud de Reasignacion Registrada", reqResp.getTitle());
        assertEquals("1", reqResp.getData()[1][0]);
        assertEquals("TCK-00001", reqResp.getData()[1][1]);
        assertEquals("SOLICITUD_TECNICO", reqResp.getData()[1][2]);
        assertEquals("PENDIENTE", reqResp.getData()[1][3]);
        assertEquals("Pedro Tec", reqResp.getData()[1][4]);
        assertEquals("Sofia Redes", reqResp.getData()[1][5]);
        assertEquals("", reqResp.getData()[1][6]);

        // Ticket sigue asignado a Pedro mientras este PENDIENTE
        assertEquals(2L, fixture.ticketRepo.tickets.get(1L).getAssignedTechnician().getId());
        // Se notifico al director por BD y SMTP
        assertEquals(1, fixture.assignmentRepo.notifications.size());
        assertEquals("director@uagrm.edu.bo", fixture.smtp.lastDirectorNotified);
        assertEquals(1L, fixture.smtp.lastRequestedAssignmentId);

        // No permite duplicar solicitud pendiente sobre el mismo ticket
        ResponseDTO duplicate = fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Otro intento\"]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNotNull(duplicate.getError());
        assertTrue(duplicate.getError().contains("already has a pending reassignment request"));

        // 2. DIRECTOR aprueba usando exactamente 3 parametros (id, aprobada=true, motivo)
        ResponseDTO approveResp = fixture.analyzer.dispatch(Lexer.parse(
                "RESOLVER_REASIGNACION[id=1, aprobada=true, motivo=\"Aprobado por especialidad\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(approveResp.getError());
        assertEquals("Reasignacion Aprobada", approveResp.getTitle());
        assertEquals("APROBADA", approveResp.getData()[1][3]);
        assertEquals("Carlos Dir", approveResp.getData()[1][6]);
        assertEquals("Aprobado por especialidad", approveResp.getData()[1][8]);

        // Ticket ahora pertenece a Sofia (id=3)
        assertEquals(3L, fixture.ticketRepo.tickets.get(1L).getAssignedTechnician().getId());
        assertTrue(fixture.smtp.assignedEmails.contains("sofia@uagrm.edu.bo"));
        assertTrue(fixture.smtp.assignedEmails.contains("pedro@uagrm.edu.bo"));

        // No permite volver a resolver una solicitud ya aprobada
        ResponseDTO resolveAgain = fixture.analyzer.dispatch(Lexer.parse(
                "RESOLVER_REASIGNACION[id=1, aprobada=false]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(resolveAgain.getError());
        assertTrue(resolveAgain.getError().contains("already in status APROBADA"));
    }

    @Test
    void directorRejectionKeepsCurrentTechnicianAndNotifiesRequester() {
        TestFixture fixture = new TestFixture();

        ResponseDTO reqResp = fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Carga alta\"]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNull(reqResp.getError());

        ResponseDTO rejectResp = fixture.analyzer.dispatch(Lexer.parse(
                "RESOLVER_REASIGNACION[id=1, aprobada=false, motivo=\"Sofia esta de vacaciones\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(rejectResp.getError());
        assertEquals("Reasignacion Rechazada", rejectResp.getTitle());
        assertEquals("RECHAZADA", rejectResp.getData()[1][3]);
        assertEquals("Sofia esta de vacaciones", rejectResp.getData()[1][8]);

        // Ticket sigue con Pedro (id=2)
        assertEquals(2L, fixture.ticketRepo.tickets.get(1L).getAssignedTechnician().getId());
        assertEquals("pedro@uagrm.edu.bo", fixture.smtp.lastRejectedEmail);
    }

    @Test
    void directorDirectAssignmentUpdatesTicketImmediately() {
        TestFixture fixture = new TestFixture();

        ResponseDTO directResp = fixture.analyzer.dispatch(Lexer.parse(
                "ASIGNAR_TICKET[ticket=1, tecnico=3, motivo=\"Reasignacion urgente\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(directResp.getError());
        assertEquals("Ticket Asignado Directamente", directResp.getTitle());
        assertEquals("ASIGNACION_DIRECTA", directResp.getData()[1][2]);
        assertEquals("APROBADA", directResp.getData()[1][3]);
        assertEquals("Sofia Redes", directResp.getData()[1][5]);
        assertEquals("Carlos Dir", directResp.getData()[1][6]);
        assertEquals(3L, fixture.ticketRepo.tickets.get(1L).getAssignedTechnician().getId());
        assertTrue(fixture.smtp.assignedEmails.contains("sofia@uagrm.edu.bo"));
        assertTrue(fixture.smtp.assignedEmails.contains("pedro@uagrm.edu.bo"));
    }

    @Test
    void enforcesRoleRestrictionsSchemaValidationAndListFiltering() {
        TestFixture fixture = new TestFixture();

        // RESOLVER_REASIGNACION rechaza parametro desconocido 'tecnico'
        ResponseDTO unknownKey = fixture.analyzer.dispatch(Lexer.parse(
                "RESOLVER_REASIGNACION[id=1, aprobada=true, tecnico=3]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(unknownKey.getError());
        assertTrue(unknownKey.getError().contains("Unknown parameter 'tecnico'"));

        // RESOLVER_REASIGNACION rechaza string en 'aprobada'
        ResponseDTO wrongType = fixture.analyzer.dispatch(Lexer.parse(
                "RESOLVER_REASIGNACION[id=1, aprobada=\"true\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(wrongType.getError());
        assertTrue(wrongType.getError().contains("boolean"));

        // TECNICO no puede ejecutar ASIGNAR_TICKET ni RESOLVER_REASIGNACION
        ResponseDTO techDirect = fixture.analyzer.dispatch(Lexer.parse(
                "ASIGNAR_TICKET[ticket=1, tecnico=3]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNotNull(techDirect.getError());
        assertTrue(techDirect.getError().contains("Only active DIRECTOR"));

        // DIRECTOR no puede ejecutar SOLICITAR_REASIGNACION
        ResponseDTO dirRequest = fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Prueba\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(dirRequest.getError());
        assertTrue(dirRequest.getError().contains("Only active TECNICO"));

        // TECNICO no asignado al ticket no puede solicitar reasignacion
        ResponseDTO wrongTech = fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=2, motivo=\"No soy el asignado\"]")
                .withSender("sofia@uagrm.edu.bo"));
        assertNotNull(wrongTech.getError());
        assertTrue(wrongTech.getError().contains("currently assigned"));

        // Ticket CERRADO no permite reasignacion
        fixture.ticketRepo.tickets.get(2L).setStatus("CERRADO");
        ResponseDTO closedTicket = fixture.analyzer.dispatch(Lexer.parse(
                "ASIGNAR_TICKET[ticket=2, tecnico=3]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(closedTicket.getError());
        assertTrue(closedTicket.getError().contains("CERRADO"));

        // LIST_ASIGNACION filtra por rol (DIRECTOR ve todo, TECNICO solo donde participa, externo rechazado)
        fixture.analyzer.dispatch(Lexer.parse(
                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Escalado\"]")
                .withSender("pedro@uagrm.edu.bo"));

        ResponseDTO externalList = fixture.analyzer.dispatch(Lexer.parse("LIST_ASIGNACION[]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(externalList.getError());
        assertTrue(externalList.getError().contains("es_interno=true"));

        ResponseDTO dirList = fixture.analyzer.dispatch(Lexer.parse("LIST_ASIGNACION[estado=\"PENDIENTE\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(dirList.getError());
        assertEquals(2, dirList.getData().length);

        ResponseDTO sofiaList = fixture.analyzer.dispatch(Lexer.parse("LIST_ASIGNACION[ticket=1]")
                .withSender("sofia@uagrm.edu.bo"));
        assertNull(sofiaList.getError());
        assertEquals(2, sofiaList.getData().length);
    }

    private static class TestFixture {
        final InMemoryTicketRepo ticketRepo = new InMemoryTicketRepo();
        final InMemoryAssignmentRepo assignmentRepo = new InMemoryAssignmentRepo(ticketRepo);
        final RecordingSmtpService smtp = new RecordingSmtpService();
        final AssignmentService assignmentService = new AssignmentService(assignmentRepo, ticketRepo, smtp);
        final LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                new TicketService(ticketRepo, smtp),
                assignmentService,
                new BotService(null, null, null, null),
                new FaqService(null),
                new ConversationService(null),
                smtp,
                () -> null);
    }

    private static class RecordingSmtpService extends SMTPService {
        String lastDirectorNotified;
        Long lastRequestedAssignmentId;
        final List<String> assignedEmails = new ArrayList<>();
        String lastRejectedEmail;

        RecordingSmtpService() {
            super(null);
        }

        @Override
        public void sendReassignmentRequested(
                String directorEmail,
                Long assignmentId,
                String ticketCode,
                String ticketSubject,
                String requesterName,
                String proposedTechName,
                String reason) {
            this.lastDirectorNotified = directorEmail;
            this.lastRequestedAssignmentId = assignmentId;
        }

        @Override
        public void sendTicketAssigned(
                String recipientEmail,
                String ticketCode,
                String ticketSubject,
                String assignedTechName,
                String directorName,
                String reason,
                boolean isNewAssignee) {
            this.assignedEmails.add(recipientEmail);
        }

        @Override
        public void sendReassignmentRejected(
                String requesterEmail,
                Long assignmentId,
                String ticketCode,
                String ticketSubject,
                String directorName,
                String reason) {
            this.lastRejectedEmail = requesterEmail;
        }
    }

    private static class InMemoryTicketRepo extends TicketRepository {
        final Map<Long, User> users = new LinkedHashMap<>();
        final Map<Long, Ticket> tickets = new LinkedHashMap<>();

        InMemoryTicketRepo() {
            super(() -> null);
            Role dirRole = role(1L, "DIRECTOR", true);
            Role techRole = role(2L, "TECNICO", true);
            Role docRole = role(3L, "DOCENTE", false);

            User director = user(1L, "Carlos", "Dir", "director@uagrm.edu.bo", dirRole, true);
            User pedro = user(2L, "Pedro", "Tec", "pedro@uagrm.edu.bo", techRole, true);
            User sofia = user(3L, "Sofia", "Redes", "sofia@uagrm.edu.bo", techRole, true);
            User docente = user(4L, "Ana", "Docente", "docente@uagrm.edu.bo", docRole, true);

            users.put(director.getId(), director);
            users.put(pedro.getId(), pedro);
            users.put(sofia.getId(), sofia);
            users.put(docente.getId(), docente);

            Ticket t1 = new Ticket();
            t1.setId(1L);
            t1.setCode("TCK-00001");
            t1.setSubject("Falla VPN");
            t1.setStatus("EN_ESPERA");
            t1.setRequester(docente);
            t1.setAssignedTechnician(pedro);
            tickets.put(1L, t1);

            Ticket t2 = new Ticket();
            t2.setId(2L);
            t2.setCode("TCK-00002");
            t2.setSubject("Caso cerrado");
            t2.setStatus("EN_ESPERA");
            t2.setRequester(docente);
            t2.setAssignedTechnician(pedro);
            tickets.put(2L, t2);
        }

        private Role role(Long id, String name, boolean internal) {
            Role r = new Role();
            r.setId(id);
            r.setName(name);
            r.setInternal(internal);
            return r;
        }

        private User user(Long id, String name, String lastName, String email, Role role, boolean active) {
            User u = new User();
            u.setId(id);
            u.setName(name);
            u.setLastName(lastName);
            u.setEmail(email);
            u.setRole(role);
            u.setActive(active);
            return u;
        }

        @Override
        public Optional<Ticket> findByIdWithDetails(Long id) {
            return Optional.ofNullable(tickets.get(id));
        }

        @Override
        public Optional<User> findUserById(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Optional<User> findActiveUserByEmail(String email) {
            if (email == null) {
                return Optional.empty();
            }
            return users.values().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getActive())
                            && u.getEmail().equalsIgnoreCase(email.trim()))
                    .findFirst();
        }
    }

    private static class InMemoryAssignmentRepo extends AssignmentRepository {
        private final InMemoryTicketRepo ticketRepo;
        final Map<Long, Assignment> store = new LinkedHashMap<>();
        final List<Notification> notifications = new ArrayList<>();
        private long seq = 1L;

        InMemoryAssignmentRepo(InMemoryTicketRepo ticketRepo) {
            super(() -> null);
            this.ticketRepo = ticketRepo;
        }

        @Override
        public boolean existsPendingByTicketId(Long ticketId) {
            return store.values().stream()
                    .anyMatch(a -> a.getTicket() != null
                            && ticketId.equals(a.getTicket().getId())
                            && "PENDIENTE".equalsIgnoreCase(a.getStatus()));
        }

        @Override
        public Optional<Assignment> findByIdWithDetails(Long id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Assignment> findAllWithDetails(String statusFilter, Long ticketIdFilter, Long participantUserIdFilter) {
            return store.values().stream()
                    .filter(a -> statusFilter == null || statusFilter.equalsIgnoreCase(a.getStatus()))
                    .filter(a -> ticketIdFilter == null
                            || (a.getTicket() != null && ticketIdFilter.equals(a.getTicket().getId())))
                    .filter(a -> participantUserIdFilter == null
                            || a.getParticipants().stream().anyMatch(
                                    p -> p.getUser() != null && participantUserIdFilter.equals(p.getUser().getId())))
                    .sorted(Comparator.comparing(Assignment::getId).reversed())
                    .toList();
        }

        @Override
        public List<User> findActiveDirectors() {
            return ticketRepo.users.values().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getActive())
                            && u.getRole() != null
                            && "DIRECTOR".equalsIgnoreCase(u.getRole().getName().toUpperCase(Locale.ROOT)))
                    .toList();
        }

        @Override
        public Assignment createRequest(Assignment assignment, List<Notification> notifs) {
            assignment.setId(seq++);
            store.put(assignment.getId(), assignment);
            if (notifs != null) {
                notifications.addAll(notifs);
            }
            return assignment;
        }

        @Override
        public Assignment createDirectAssignment(
                Long ticketId,
                Long newTechnicianId,
                Assignment assignment,
                List<Notification> notifs) {
            Ticket ticket = ticketRepo.tickets.get(ticketId);
            ticket.setAssignedTechnician(ticketRepo.users.get(newTechnicianId));
            assignment.setId(seq++);
            assignment.setTicket(ticket);
            store.put(assignment.getId(), assignment);
            if (notifs != null) {
                notifications.addAll(notifs);
            }
            return assignment;
        }

        @Override
        public Assignment resolveRequest(
                Long assignmentId,
                boolean approved,
                String resolutionReason,
                Long approverUserId,
                Long targetTechnicianId,
                LocalDateTime resolvedAt,
                List<Notification> notifs) {
            Assignment assignment = store.get(assignmentId);
            assignment.setStatus(approved ? "APROBADA" : "RECHAZADA");
            assignment.setResolutionReason(resolutionReason);
            assignment.setResolvedAt(resolvedAt);

            UserAssignment approver = new UserAssignment();
            approver.setAssignment(assignment);
            approver.setUser(ticketRepo.users.get(approverUserId));
            approver.setParticipationRole("APROBADOR");
            approver.setActionAt(resolvedAt);
            assignment.getParticipants().add(approver);

            if (approved && targetTechnicianId != null) {
                assignment.getTicket().setAssignedTechnician(ticketRepo.users.get(targetTechnicianId));
            }
            if (notifs != null) {
                notifications.addAll(notifs);
            }
            return assignment;
        }
    }
}
