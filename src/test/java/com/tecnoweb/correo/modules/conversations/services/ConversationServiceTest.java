package com.tecnoweb.correo.modules.conversations.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.conversations.repositories.ConversationRepository;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConversationServiceTest {

    private static final String DIRECTOR_EMAIL = "director@uagrm.edu.bo";
    private static final String STUDENT_EMAIL = "ana@uagrm.edu.bo";

    private User director;
    private User student;
    private FakeRepo repository;
    private ConversationService service;

    @BeforeEach
    void setUp() {
        director = buildUser(1L, DIRECTOR_EMAIL, true);
        student = buildUser(2L, STUDENT_EMAIL, false);
        repository = new FakeRepo(List.of(
                buildConversation(1L, student, true, null),
                buildConversation(2L, student, false, "TCK-00001"),
                buildConversation(3L, director, false, null),
                buildConversation(4L, student, false, null)));
        UserService userService = new UserService(
                new UserRepository(() -> null) {
                    @Override
                    public Optional<User> findActiveByEmailIgnoreCase(String email) {
                        return List.of(director, student).stream()
                                .filter(user -> user.getEmail().equalsIgnoreCase(email))
                                .findFirst();
                    }
                },
                null,
                null,
                null);
        service = new ConversationService(repository, userService);
    }

    @Test
    void internalRoleSeesEveryConversation() {
        ResponseDTO response = service.list(command("LIST_CONVERSACION[]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertEquals(5, response.getData().length);
        assertNull(repository.lastUserFilter);
    }

    @Test
    void otherRolesOnlySeeTheirOwnConversations() {
        ResponseDTO response = service.list(command("LIST_CONVERSACION[]", STUDENT_EMAIL));

        assertNull(response.getError());
        assertEquals(4, response.getData().length);
        assertEquals(2L, repository.lastUserFilter);
        assertTrue(response.getData()[1][1].contains(STUDENT_EMAIL));
    }

    @Test
    void passesResolvedAndTicketFiltersAndShowsTicketCode() {
        ResponseDTO response = service.list(command("LIST_CONVERSACION[resuelto=false, ticket=true]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertEquals(false, repository.lastResolvedFilter);
        assertEquals(true, repository.lastTicketFilter);
        assertEquals("TCK-00001", response.getData()[1][4]);
    }

    @Test
    void rejectsNonBooleanFilters() {
        ResponseDTO response = service.list(command("LIST_CONVERSACION[resuelto=\"si\"]", DIRECTOR_EMAIL));

        assertNotNull(response.getError());
    }

    @Test
    void auditSummarizesBotResolutionsWithTicketTakingPrecedence() {
        ResponseDTO response = service.audit(command("AUDITAR_BOT[]", DIRECTOR_EMAIL));

        assertNull(response.getError());
        assertEquals("Bot Audit", response.getTitle());
        assertEquals("4", response.getData()[1][1]);
        assertEquals("1", response.getData()[2][1]);
        assertEquals("1", response.getData()[3][1]);
        assertEquals("2", response.getData()[4][1]);
        assertEquals("25.0%", response.getData()[5][1]);
    }

    @Test
    void auditIsRejectedForNonInternalRoles() {
        ResponseDTO response = service.audit(command("AUDITAR_BOT[]", STUDENT_EMAIL));

        assertNotNull(response.getError());
        assertTrue(response.getError().contains("internal roles"));
    }

    private static CommandDTO command(String subject, String sender) {
        return Lexer.parse(subject).withSender(sender);
    }

    private static User buildUser(Long id, String email, boolean internal) {
        Role role = new Role();
        role.setInternal(internal);
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setName("Nombre" + id);
        user.setRole(role);
        user.setActive(true);
        return user;
    }

    private static Conversation buildConversation(Long id, User user, boolean resolved, String ticketCode) {
        Conversation conversation = new Conversation();
        conversation.setId(id);
        conversation.setUser(user);
        conversation.setResolved(resolved);
        if (ticketCode != null) {
            Ticket ticket = new Ticket();
            ticket.setCode(ticketCode);
            conversation.setTicket(ticket);
        }
        return conversation;
    }

    private class FakeRepo extends ConversationRepository {
        private final List<Conversation> all;
        Boolean lastResolvedFilter;
        Boolean lastTicketFilter;
        Long lastUserFilter;

        FakeRepo(List<Conversation> all) {
            super(() -> null);
            this.all = all;
        }

        @Override
        public List<Conversation> findAllWithDetails(Boolean resolved, Boolean hasTicket, Long userId) {
            lastResolvedFilter = resolved;
            lastTicketFilter = hasTicket;
            lastUserFilter = userId;
            return all.stream()
                    .filter(c -> userId == null || c.getUser().getId().equals(userId))
                    .filter(c -> resolved == null || resolved.equals(c.getResolved()))
                    .filter(c -> hasTicket == null || hasTicket == (c.getTicket() != null))
                    .toList();
        }

        @Override
        public Map<Long, Long> countMessagesByConversation() {
            return Map.of(1L, 2L, 2L, 4L);
        }
    }
}
