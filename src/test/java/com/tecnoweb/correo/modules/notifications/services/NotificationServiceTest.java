package com.tecnoweb.correo.modules.notifications.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.assignments.repositories.AssignmentRepository;
import com.tecnoweb.correo.modules.assignments.services.AssignmentService;
import com.tecnoweb.correo.modules.categories.repositories.CategoryRepository;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.conversations.repositories.ConversationRepository;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.faq.services.BotService;
import com.tecnoweb.correo.modules.faq.services.FaqService;
import com.tecnoweb.correo.modules.notifications.repositories.NotificationRepository;
import com.tecnoweb.correo.modules.priorities.repositories.PriorityRepository;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.tickets.services.TicketAttachmentStorageService;
import com.tecnoweb.correo.modules.tickets.services.TicketService;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.TicketMessage;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.IncomingMailMessage;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    @Test
    void parsesAllExcelJsonPayloadsIntoSpanishKeyValues() {
        assertEquals(
                "Total Pendientes: 4 | Horas Limite: 24",
                NotificationService.parseDatosJsonToSpanish("{\"total_pendientes\":4,\"horas_limite\":24}"));
        assertEquals(
                "ID Ticket: 5 | ID Reasignacion: 2",
                NotificationService.parseDatosJsonToSpanish("{\"ticket_id\":5,\"reasignacion_id\":2}"));
        assertEquals(
                "Total: 17 | Sin Asignar: 0",
                NotificationService.parseDatosJsonToSpanish("{\"total\":17,\"sin_asignar\":0}"));
        assertEquals(
                "Motivo: No justifica",
                NotificationService.parseDatosJsonToSpanish("{\"motivo\":\"No justifica\"}"));
        assertEquals(
                "ID Ticket: 1 | Codigo: TCK-00001 | Estado Anterior: EN_ESPERA | Nuevo Estado: RESUELTO",
                NotificationService.parseDatosJsonToSpanish(
                        "{\"ticket_id\":1,\"codigo\":\"TCK-00001\",\"estado_anterior\":\"EN_ESPERA\",\"nuevo_estado\":\"RESUELTO\"}"));
        assertEquals("-", NotificationService.parseDatosJsonToSpanish(null));
        assertEquals("-", NotificationService.parseDatosJsonToSpanish("   "));
    }

    @Test
    void recordsNotificationsOnTicketCreateReplyAndStatusChangeAndListsPaginatedDescendingInSpanish() {
        InMemoryEnv env = new InMemoryEnv();

        ResponseDTO createdResp = env.analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Error en aula virtual\", descripcion=\"No carga el examen\", categoria=[1], prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));
        assertNull(createdResp.getError());
        assertEquals(1, env.notificationRepo.store.size());
        Notification createdNotif = env.notificationRepo.store.get(0);
        assertEquals("TICKET_ASIGNADO", createdNotif.getType());
        assertEquals("director@uagrm.edu.bo", createdNotif.getUser().getEmail());
        assertFalse(createdNotif.getRead());
        assertNull(createdNotif.getReadAt());
        createdNotif.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 10));

        ResponseDTO replyResp = env.analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Ya habilitamos tu examen, verifica por favor.\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(replyResp.getError());
        assertEquals(2, env.notificationRepo.store.size());
        Notification supportReplyNotif = env.notificationRepo.store.get(1);
        assertEquals("RESPUESTA_SOPORTE", supportReplyNotif.getType());
        assertEquals("docente@uagrm.edu.bo", supportReplyNotif.getUser().getEmail());
        assertEquals("{\"ticket_id\":1,\"codigo\":\"TCK-00001\",\"estado\":\"ESPERANDO_POR_CLIENTE\"}",
                supportReplyNotif.getData());
        supportReplyNotif.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 20));

        Optional<ResponseDTO> clientReply = env.ticketService.handleIncomingReply(new IncomingMailMessage(
                "docente@uagrm.edu.bo",
                "Ana Docente",
                "Re: TCK-00001:Error en aula virtual",
                "<reply-client-1@mail.test>",
                List.of(),
                "Sigue apareciendo un mensaje en blanco.",
                List.of()));
        assertTrue(clientReply.isPresent());
        assertNull(clientReply.get().getError());
        assertEquals(3, env.notificationRepo.store.size());
        Notification clientReplyNotif = env.notificationRepo.store.get(2);
        assertEquals("RESPUESTA_CLIENTE", clientReplyNotif.getType());
        assertEquals("director@uagrm.edu.bo", clientReplyNotif.getUser().getEmail());
        clientReplyNotif.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 30));

        ResponseDTO resolvedResp = env.analyzer.dispatch(Lexer.parse("RESOLVER_TICKET[id=1]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(resolvedResp.getError());
        assertEquals(4, env.notificationRepo.store.size());
        Notification resolvedNotif = env.notificationRepo.store.get(3);
        assertEquals("CAMBIO_ESTADO_TICKET", resolvedNotif.getType());
        assertEquals("docente@uagrm.edu.bo", resolvedNotif.getUser().getEmail());
        resolvedNotif.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 40));

        ResponseDTO closedResp = env.analyzer.dispatch(Lexer.parse("CERRAR_TICKET[id=1]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(closedResp.getError());
        assertEquals(5, env.notificationRepo.store.size());
        Notification closedNotif = env.notificationRepo.store.get(4);
        assertEquals("CAMBIO_ESTADO_TICKET", closedNotif.getType());
        closedNotif.setCreatedAt(LocalDateTime.of(2026, 11, 20, 9, 50));

        ResponseDTO page1 = env.analyzer.dispatch(Lexer.parse("LIST_NOTIFICACION[page=1, limit=2]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(page1.getError());
        assertEquals("Notificaciones", page1.getTitle());
        assertTrue(page1.getSectionSubtitle().contains("Pagina 1 de 3"));
        assertTrue(page1.getSectionSubtitle().contains("LIST_NOTIFICACION[page=2, limit=2]"));

        String[] headers = page1.getData()[0];
        assertEquals(8, headers.length);
        assertEquals("ID", headers[0]);
        assertEquals("Usuario", headers[1]);
        assertEquals("Tipo", headers[2]);
        assertEquals("Titulo", headers[3]);
        assertEquals("Mensaje", headers[4]);
        assertEquals("Ticket", headers[5]);
        assertEquals("Datos", headers[6]);
        assertEquals("Fecha Creacion", headers[7]);

        assertEquals("5", page1.getData()[1][0]);
        assertEquals("ID Ticket: 1 | Codigo: TCK-00001 | Estado Anterior: RESUELTO | Nuevo Estado: CERRADO",
                page1.getData()[1][6]);
        assertEquals("4", page1.getData()[2][0]);
        assertEquals("ID Ticket: 1 | Codigo: TCK-00001 | Estado Anterior: CLIENTE_ESPERANDO_RESPUESTA | Nuevo Estado: RESUELTO",
                page1.getData()[2][6]);

        ResponseDTO docenteList = env.analyzer.dispatch(Lexer.parse("LIST_NOTIFICACION[]")
                .withSender("docente@uagrm.edu.bo"));
        assertNull(docenteList.getError());
        assertEquals(4, docenteList.getData().length);

        ResponseDTO invalidKey = env.analyzer.dispatch(Lexer.parse("LIST_NOTIFICACION[page=1, tipo=\"X\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(invalidKey.getError());
        assertTrue(invalidKey.getError().contains("Unknown parameter 'tipo'"));

        ResponseDTO limitExceeded = env.analyzer.dispatch(Lexer.parse("LIST_NOTIFICACION[page=1, limit=11]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(limitExceeded.getError());
        assertTrue(limitExceeded.getError().contains("cannot exceed 10"));
    }

    private static class InMemoryEnv {
        final InMemoryTicketRepo ticketRepo = new InMemoryTicketRepo();
        final InMemoryUserRepo userRepo = new InMemoryUserRepo(ticketRepo.users);
        final CategoryService categoryService = new CategoryService(new CategoryRepository(() -> null) {
            @Override
            public List<Category> findByIds(List<Long> ids) {
                return ids.contains(1L) ? List.of(ticketRepo.cat1) : List.of();
            }
        });
        final PriorityService priorityService = new PriorityService(new PriorityRepository(() -> null) {
            @Override
            public Optional<Priority> findById(Long id) {
                return id.equals(1L) ? Optional.of(ticketRepo.prio1) : Optional.empty();
            }
        });
        final UserService userService = new UserService(userRepo, null, categoryService, priorityService);
        final InMemoryNotificationRepo notificationRepo = new InMemoryNotificationRepo();
        final NotificationService notificationService = new NotificationService(notificationRepo, userService);
        final ConversationService conversationService = new ConversationService(new InMemoryConversationRepo(), userService);
        final SMTPService smtp = new SMTPService(null);
        final TicketService ticketService = new TicketService(
                ticketRepo,
                smtp,
                new TicketAttachmentStorageService(),
                userService,
                priorityService,
                categoryService,
                conversationService,
                notificationService);
        final AssignmentService assignmentService = new AssignmentService(
                new AssignmentRepository(() -> null),
                ticketService,
                userService,
                smtp,
                notificationService);
        final LexicalAnalyzer analyzer = new LexicalAnalyzer(
                categoryService,
                priorityService,
                new RoleService(null),
                userService,
                ticketService,
                assignmentService,
                new BotService(null, null, null, null),
                new FaqService(null),
                conversationService,
                notificationService,
                smtp,
                () -> null);
    }

    private static class InMemoryConversationRepo extends ConversationRepository {
        InMemoryConversationRepo() {
            super(() -> null);
        }

        @Override
        public Optional<Conversation> findLatestWithoutTicketByUserId(Long userId) {
            return Optional.empty();
        }
    }

    private static class InMemoryUserRepo extends UserRepository {
        private final Map<Long, User> users;

        InMemoryUserRepo(Map<Long, User> users) {
            super(() -> null);
            this.users = users;
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Optional<User> findByEmailIgnoreCase(String email) {
            if (email == null) {
                return Optional.empty();
            }
            return users.values().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase(email.trim()))
                    .findFirst();
        }

        @Override
        public Optional<User> findActiveByEmailIgnoreCase(String email) {
            if (email == null) {
                return Optional.empty();
            }
            return users.values().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getActive())
                            && u.getEmail().equalsIgnoreCase(email.trim()))
                    .findFirst();
        }

        @Override
        public List<User> findActiveSupportUsersWithCompetencies() {
            return users.values().stream()
                    .filter(u -> Boolean.TRUE.equals(u.getRole().getInternal()))
                    .toList();
        }
    }

    private static class InMemoryNotificationRepo extends NotificationRepository {
        final List<Notification> store = new ArrayList<>();
        private long seq = 1L;

        InMemoryNotificationRepo() {
            super(() -> null);
        }

        @Override
        public Notification create(Notification notification) {
            if (notification.getId() == null) {
                notification.setId(seq++);
            }
            if (notification.getCreatedAt() == null) {
                notification.setCreatedAt(LocalDateTime.now());
            }
            notification.setRead(Boolean.FALSE);
            notification.setReadAt(null);
            store.add(notification);
            return notification;
        }

        @Override
        public List<Notification> createAll(List<Notification> notifications) {
            for (Notification n : notifications) {
                create(n);
            }
            return notifications;
        }

        @Override
        public long countByUserId(Long userIdFilter) {
            return store.stream()
                    .filter(n -> userIdFilter == null
                            || (n.getUser() != null && userIdFilter.equals(n.getUser().getId())))
                    .count();
        }

        @Override
        public List<Notification> findPageWithDetails(Long userIdFilter, int page, int limit) {
            int offset = (page - 1) * limit;
            return store.stream()
                    .filter(n -> userIdFilter == null
                            || (n.getUser() != null && userIdFilter.equals(n.getUser().getId())))
                    .sorted(Comparator.comparing(Notification::getCreatedAt)
                            .thenComparing(Notification::getId)
                            .reversed())
                    .skip(offset)
                    .limit(limit)
                    .toList();
        }
    }

    private static class InMemoryTicketRepo extends TicketRepository {
        final Map<Long, User> users = new LinkedHashMap<>();
        final Map<Long, Ticket> tickets = new LinkedHashMap<>();
        final Category cat1 = new Category();
        final Priority prio1 = new Priority();
        private long ticketSeq = 1L;

        InMemoryTicketRepo() {
            super(() -> null);
            cat1.setId(1L);
            cat1.setName("Acceso Moodle");
            cat1.setActive(true);

            prio1.setId(1L);
            prio1.setName("Alta");
            prio1.setCode("ALTA");
            prio1.setWeightLevel(1);
            prio1.setSlaResolutionHours(4);
            prio1.setActive(true);

            Role dirRole = new Role();
            dirRole.setId(1L);
            dirRole.setName("DIRECTOR");
            dirRole.setInternal(true);

            Role docRole = new Role();
            docRole.setId(2L);
            docRole.setName("DOCENTE");
            docRole.setInternal(false);

            User director = new User();
            director.setId(1L);
            director.setName("Carlos");
            director.setLastName("Rojas");
            director.setEmail("director@uagrm.edu.bo");
            director.setRole(dirRole);
            director.setActive(true);
            director.setCategories(Set.of(cat1));
            director.setPriorities(Set.of(prio1));

            User docente = new User();
            docente.setId(2L);
            docente.setName("Ana");
            docente.setLastName("Docente");
            docente.setEmail("docente@uagrm.edu.bo");
            docente.setRole(docRole);
            docente.setActive(true);

            users.put(director.getId(), director);
            users.put(docente.getId(), docente);
        }

        @Override
        public int findNextCorrelative() {
            return (int) ticketSeq;
        }

        @Override
        public Ticket create(Ticket ticket) {
            ticket.setId(ticketSeq++);
            ticket.setCreatedAt(LocalDateTime.now());
            ticket.setUpdatedAt(LocalDateTime.now());
            tickets.put(ticket.getId(), ticket);
            return ticket;
        }

        @Override
        public Optional<Ticket> updateEmailThread(Long ticketId, String emailThread) {
            Ticket t = tickets.get(ticketId);
            if (t != null) {
                t.setEmailThread(emailThread);
            }
            return Optional.ofNullable(t);
        }

        @Override
        public Optional<Ticket> findByIdWithDetails(Long id) {
            return Optional.ofNullable(tickets.get(id));
        }

        @Override
        public Optional<Ticket> findByCode(String code) {
            return tickets.values().stream()
                    .filter(t -> t.getCode().equalsIgnoreCase(code.trim().toUpperCase(Locale.ROOT)))
                    .findFirst();
        }

        @Override
        public boolean existsMessageByEmailMessageId(String emailMessageId) {
            return false;
        }

        @Override
        public TicketMessage saveReply(Ticket ticket, TicketMessage message) {
            message.setId(1L);
            message.setCreatedAt(LocalDateTime.now());
            return message;
        }

        @Override
        public Ticket updateLifecycleState(Ticket ticket) {
            tickets.put(ticket.getId(), ticket);
            return ticket;
        }
    }
}
