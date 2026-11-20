package com.tecnoweb.correo.modules.faq.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.faq.repositories.FaqRepository;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FaqServiceTest {

    private static final String INTERNAL_EMAIL = "director@uagrm.edu.bo";
    private static final String STUDENT_EMAIL = "ana@uagrm.edu.bo";

    private InMemoryFaqRepo repository;
    private FaqService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryFaqRepo();
        UserService userService = new UserService(
                new UserRepository(() -> null) {
                    @Override
                    public Optional<User> findActiveInternalByEmailIgnoreCase(String email) {
                        if (!INTERNAL_EMAIL.equalsIgnoreCase(email)) {
                            return Optional.empty();
                        }
                        Role role = new Role();
                        role.setInternal(true);
                        User user = new User();
                        user.setId(1L);
                        user.setEmail(email);
                        user.setActive(true);
                        user.setRole(role);
                        return Optional.of(user);
                    }
                },
                null,
                null,
                null);
        service = new FaqService(repository, userService);
    }

    @Test
    void createsAnActiveFaq() {
        ResponseDTO response = service.create(command(
                "INSERT_FAQ[pregunta=\"Olvide mi contrasena\", respuesta=\"Usa el enlace.\"]", INTERNAL_EMAIL));

        assertNull(response.getError());
        assertEquals("FAQ Created", response.getTitle());
        assertEquals("Olvide mi contrasena", response.getData()[1][1]);
        assertEquals("true", response.getData()[1][3]);
    }

    @Test
    void rejectsDuplicateQuestion() {
        service.create(command("INSERT_FAQ[pregunta=\"Hola\", respuesta=\"Uno\"]", INTERNAL_EMAIL));

        ResponseDTO duplicate = service.create(command(
                "INSERT_FAQ[pregunta=\"hola\", respuesta=\"Dos\"]", INTERNAL_EMAIL));

        assertNotNull(duplicate.getError());
        assertTrue(duplicate.getError().contains("already exists"));
    }

    @Test
    void updatesQuestionAnswerAndActiveFlag() {
        service.create(command("INSERT_FAQ[pregunta=\"Hola\", respuesta=\"Uno\"]", INTERNAL_EMAIL));

        ResponseDTO updated = service.update(command(
                "UPDATE_FAQ[id=1, pregunta=\"Hola 2\", respuesta=\"Dos\", activo=false]", INTERNAL_EMAIL));

        assertNull(updated.getError());
        assertEquals("Hola 2", updated.getData()[1][1]);
        assertEquals("Dos", updated.getData()[1][2]);
        assertEquals("false", updated.getData()[1][3]);
    }

    @Test
    void deactivatesInsteadOfDeleting() {
        service.create(command("INSERT_FAQ[pregunta=\"Hola\", respuesta=\"Uno\"]", INTERNAL_EMAIL));

        ResponseDTO deactivated = service.deactivate(command("DELETE_FAQ[id=1]", INTERNAL_EMAIL));

        assertNull(deactivated.getError());
        assertEquals("false", deactivated.getData()[1][3]);
        assertEquals(1, repository.store.size());
    }

    @Test
    void listsOnlyActiveFaqsByDefaultFilter() {
        service.create(command("INSERT_FAQ[pregunta=\"Uno\", respuesta=\"a\"]", INTERNAL_EMAIL));
        service.create(command("INSERT_FAQ[pregunta=\"Dos\", respuesta=\"b\"]", INTERNAL_EMAIL));
        service.deactivate(command("DELETE_FAQ[id=2]", INTERNAL_EMAIL));

        ResponseDTO active = service.list(command("LIST_FAQ[activo=true]", INTERNAL_EMAIL));

        assertEquals("Active FAQs", active.getTitle());
        assertEquals(2, active.getData().length);
    }

    @Test
    void rejectsEveryCommandForNonInternalRoles() {
        assertNotNull(service.list(command("LIST_FAQ[]", STUDENT_EMAIL)).getError());
        assertNotNull(service.show(command("SHOW_FAQ[id=1]", STUDENT_EMAIL)).getError());
        ResponseDTO insert = service.create(command(
                "INSERT_FAQ[pregunta=\"Hola\", respuesta=\"Uno\"]", STUDENT_EMAIL));
        assertNotNull(insert.getError());
        assertTrue(insert.getError().contains("internal roles"));
        assertNotNull(service.update(command(
                "UPDATE_FAQ[id=1, pregunta=\"x\", respuesta=\"y\"]", STUDENT_EMAIL)).getError());
        assertNotNull(service.deactivate(command("DELETE_FAQ[id=1]", STUDENT_EMAIL)).getError());
        assertFalse(repository.created);
    }

    private static com.tecnoweb.correo.shared.core.dto.CommandDTO command(String subject, String sender) {
        return Lexer.parse(subject).withSender(sender);
    }

    private static class InMemoryFaqRepo extends FaqRepository {
        final List<Faq> store = new ArrayList<>();
        boolean created;
        private long nextId = 1L;

        InMemoryFaqRepo() {
            super(() -> null);
        }

        @Override
        public List<Faq> findAll(Boolean activeFilter) {
            return store.stream()
                    .filter(faq -> activeFilter == null || activeFilter.equals(faq.getActive()))
                    .toList();
        }

        @Override
        public Optional<Faq> findById(Long id) {
            return store.stream().filter(faq -> faq.getId().equals(id)).findFirst();
        }

        @Override
        public Optional<Faq> findByQuestionIgnoreCase(String question) {
            return store.stream().filter(faq -> faq.getQuestion().equalsIgnoreCase(question)).findFirst();
        }

        @Override
        public Faq create(Faq faq) {
            faq.setId(nextId++);
            store.add(faq);
            created = true;
            return faq;
        }

        @Override
        public Faq update(Faq faq) {
            return faq;
        }

        @Override
        public Optional<Faq> deactivate(Long id) {
            Optional<Faq> faq = findById(id);
            faq.ifPresent(found -> found.setActive(Boolean.FALSE));
            return faq;
        }
    }
}
