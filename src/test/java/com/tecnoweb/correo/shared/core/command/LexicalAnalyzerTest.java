package com.tecnoweb.correo.shared.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categories.repositories.CategoryRepository;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.repositories.PriorityRepository;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.repositories.RoleRepository;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LexicalAnalyzerTest {

    @TempDir
    Path logDir;

    @Test
    void logsFailedCommandsAsWarningsAndSuccessfulOnesAsInfo() throws IOException {
        AppLogger.configureFileLogging(logDir);
        try {
            LexicalAnalyzer.logCommandOutcome(
                    Lexer.parse("SHOW_FAQ[id=9]"),
                    "ana@uagrm.edu.bo",
                    CommandInputValidator.errorResponse("FAQ not found with id: 9"));
            LexicalAnalyzer.logCommandOutcome(
                    Lexer.parse("LIST_FAQ[]"),
                    "ana@uagrm.edu.bo",
                    new ResponseDTO("Active FAQs", new String[0][0], null));
        } finally {
            AppLogger.configureFileLogging(null);
        }

        String log = Files.readString(logDir.resolve("access.log"));
        assertTrue(log.contains(
                "[WARNING] ANALYZER - Command SHOW_FAQ from ana@uagrm.edu.bo failed: FAQ not found with id: 9"));
        assertTrue(log.contains("[INFO] ANALYZER - Executed command LIST_FAQ for ana@uagrm.edu.bo"));
        assertEquals(2, log.lines().count());
    }

    @Test
    void rejectsWrongParameterTypesAndShowsExpectedSignatureWhenMissingFields() {
        LexicalAnalyzer analyzer = buildAnalyzer();

        CommandDTO quotedInt = Lexer.parse("INSERT_PRIORIDAD[nombre=\"Baja\", codigo=\"LOW\", peso=\"1\", horas=20]");
        ResponseDTO typeError = analyzer.dispatch(quotedInt);
        assertNotNull(typeError.getError());
        assertTrue(typeError.getError().contains("unquoted integer"));
        assertTrue(typeError.getError().contains("nombre: string, codigo: string, peso: int, horas: int"));

        CommandDTO missingHoras = Lexer.parse("INSERT_PRIORIDAD[nombre=\"Baja\", codigo=\"LOW\", peso=1]");
        ResponseDTO missingError = analyzer.dispatch(missingHoras);
        assertNotNull(missingError.getError());
        assertTrue(missingError.getError().contains("horas"));
        assertTrue(missingError.getError().contains("INSERT_PRIORIDAD[nombre: string, codigo: string, peso: int, horas: int]"));

        CommandDTO unknownKey = Lexer.parse("INSERT_CATEGORIA[titulo=\"Redes\"]");
        ResponseDTO unknownKeyError = analyzer.dispatch(unknownKey);
        assertNotNull(unknownKeyError.getError());
        assertTrue(unknownKeyError.getError().contains("Unknown parameter 'titulo'"));
    }

    @Test
    void executesCategoryAndPriorityCrudFlowsWithNamedParameters() {
        LexicalAnalyzer analyzer = buildAnalyzer();

        ResponseDTO catCreated = analyzer.dispatch(Lexer.parse(
                "INSERT_CATEGORIA[nombre=\"Subir examenes\", descripcion=\"Problemas para subir examenes\"]"
        ));
        assertNull(catCreated.getError());
        assertEquals("Category Created", catCreated.getTitle());
        assertEquals("Subir examenes", catCreated.getData()[1][1]);

        ResponseDTO catUpdated = analyzer.dispatch(Lexer.parse(
                "UPDATE_CATEGORIA[activo=false, nombre=\"Subir examenes v2\", id=1]"
        ));
        assertNull(catUpdated.getError());
        assertEquals("false", catUpdated.getData()[1][3]);

        ResponseDTO catListAll = analyzer.dispatch(Lexer.parse("LIST_CATEGORIA[todos=true]"));
        assertNull(catListAll.getError());
        assertEquals(2, catListAll.getData().length);

        ResponseDTO prioCreated = analyzer.dispatch(Lexer.parse(
                "INSERT_PRIORIDAD[nombre=\"Baja\", codigo=\"LOW\", peso=1, horas=20]"
        ));
        assertNull(prioCreated.getError());
        assertEquals("Priority Created", prioCreated.getTitle());
        assertEquals("LOW", prioCreated.getData()[1][2]);
        assertEquals("20", prioCreated.getData()[1][4]);

        ResponseDTO prioDeleted = analyzer.dispatch(Lexer.parse("DELETE_PRIORIDAD[id=1]"));
        assertNull(prioDeleted.getError());
        assertEquals("false", prioDeleted.getData()[1][5]);
    }

    @Test
    void listsRolesAndRejectsUnsupportedRoleParameters() {
        LexicalAnalyzer analyzer = buildAnalyzer();

        ResponseDTO allRoles = analyzer.dispatch(Lexer.parse("LIST_ROLES[]"));
        assertNull(allRoles.getError());
        assertEquals("System Roles", allRoles.getTitle());
        assertEquals(3, allRoles.getData().length);
        assertEquals("DIRECTOR", allRoles.getData()[1][1]);
        assertEquals("ESTUDIANTE", allRoles.getData()[2][1]);

        ResponseDTO internalRoles = analyzer.dispatch(Lexer.parse("LIST_ROLES[es_interno=true]"));
        assertNull(internalRoles.getError());
        assertEquals("Internal Roles", internalRoles.getTitle());
        assertEquals(2, internalRoles.getData().length);
        assertEquals("DIRECTOR", internalRoles.getData()[1][1]);

        ResponseDTO invalidParam = analyzer.dispatch(Lexer.parse("LIST_ROLES[id=1]"));
        assertNotNull(invalidParam.getError());
        assertTrue(invalidParam.getError().contains("LIST_ROLES[] or LIST_ROLES[es_interno: boolean]"));
    }

    @Test
    void extractsTypedPositiveLongAndStringListsFromArrayParameters() {
        CommandDTO dto = Lexer.parse(
                "INSERT_USUARIO[prioridad=[1, 2, 3, 4], tags=[\"Urgente\", \"Moodle\"]]"
        );

        assertEquals(
                List.of(1L, 2L, 3L, 4L),
                CommandInputValidator.optionalPositiveLongList(dto, "prioridad", "INSERT_USUARIO[prioridad: int[]]")
        );
        assertEquals(
                List.of("Urgente", "Moodle"),
                CommandInputValidator.optionalStringList(dto, "tags", "INSERT_USUARIO[tags: string[]]")
        );
    }

    @Test
    void executesUserCrudWithRoleNameAndCategoryPriorityNamesInHtmlTable() {
        LexicalAnalyzer analyzer = buildAnalyzer();

        analyzer.dispatch(Lexer.parse(
                "INSERT_CATEGORIA[nombre=\"Subir examenes\", descripcion=\"Problemas para subir examenes\"]"
        ));
        analyzer.dispatch(Lexer.parse(
                "INSERT_CATEGORIA[nombre=\"Problemas de red\", descripcion=\"Conectividad\"]"
        ));
        analyzer.dispatch(Lexer.parse(
                "INSERT_PRIORIDAD[nombre=\"Baja\", codigo=\"LOW\", peso=1, horas=20]"
        ));
        analyzer.dispatch(Lexer.parse(
                "INSERT_PRIORIDAD[nombre=\"Alta\", codigo=\"HIGH\", peso=2, horas=4]"
        ));

        ResponseDTO created = analyzer.dispatch(Lexer.parse(
                "INSERT_USUARIO[nombre=\"Carlos\", apellido=\"Rojas\", correo=\"carlos@uagrm.edu.bo\", sesion=true, rol=\"DIRECTOR\", moodle_user_id=501, categoria=[1,2], prioridad=[1,2]]"
        ));
        assertNull(created.getError());
        assertEquals("User Created", created.getTitle());
        assertEquals("Carlos", created.getData()[1][1]);
        assertEquals("Rojas", created.getData()[1][2]);
        assertEquals("carlos@uagrm.edu.bo", created.getData()[1][3]);
        assertEquals("DIRECTOR", created.getData()[1][4]);
        assertEquals("true", created.getData()[1][5]);
        assertEquals("501", created.getData()[1][6]);
        assertEquals("Subir examenes, Problemas de red", created.getData()[1][7]);
        assertEquals("Baja, Alta", created.getData()[1][8]);
        assertEquals("true", created.getData()[1][9]);

        ResponseDTO updated = analyzer.dispatch(Lexer.parse(
                "UPDATE_USUARIO[id=1, nombre=\"Carlos\", apellido=\"Rojas\", correo=\"carlos@uagrm.edu.bo\", sesion=false, rol=\"ESTUDIANTE\", categoria=[2], prioridad=[2]]"
        ));
        assertNull(updated.getError());
        assertEquals("User Updated", updated.getTitle());
        assertEquals("ESTUDIANTE", updated.getData()[1][4]);
        assertEquals("false", updated.getData()[1][5]);
        assertEquals("Problemas de red", updated.getData()[1][7]);
        assertEquals("Alta", updated.getData()[1][8]);

        ResponseDTO partialUpdated = analyzer.dispatch(Lexer.parse(
                "UPDATE_USUARIO[id=1, categoria=[1,2], prioridad=[1]]"
        ));
        assertNull(partialUpdated.getError());
        assertEquals("User Updated", partialUpdated.getTitle());
        assertEquals("Carlos", partialUpdated.getData()[1][1]);
        assertEquals("Rojas", partialUpdated.getData()[1][2]);
        assertEquals("carlos@uagrm.edu.bo", partialUpdated.getData()[1][3]);
        assertEquals("ESTUDIANTE", partialUpdated.getData()[1][4]);
        assertEquals("false", partialUpdated.getData()[1][5]);
        assertEquals("Subir examenes, Problemas de red", partialUpdated.getData()[1][7]);
        assertEquals("Baja", partialUpdated.getData()[1][8]);

        ResponseDTO restored = analyzer.dispatch(Lexer.parse(
                "UPDATE_USUARIO[id=1, categoria=[2], prioridad=[2]]"
        ));
        assertNull(restored.getError());

        ResponseDTO shown = analyzer.dispatch(Lexer.parse("SHOW_USUARIO[id=1]"));
        assertNull(shown.getError());
        assertEquals("Problemas de red", shown.getData()[1][7]);

        ResponseDTO deactivated = analyzer.dispatch(Lexer.parse("DELETE_USUARIO[id=1]"));
        assertNull(deactivated.getError());
        assertEquals("User Deactivated", deactivated.getTitle());
        assertEquals("Problemas de red", deactivated.getData()[1][7]);
        assertEquals("false", deactivated.getData()[1][9]);

        ResponseDTO listAll = analyzer.dispatch(Lexer.parse("LIST_USUARIO[todos=true]"));
        assertNull(listAll.getError());
        assertEquals(2, listAll.getData().length);
        assertEquals("Problemas de red", listAll.getData()[1][7]);

        ResponseDTO invalidRole = analyzer.dispatch(Lexer.parse(
                "INSERT_USUARIO[nombre=\"Ana\", apellido=\"Paz\", correo=\"ana@uagrm.edu.bo\", sesion=false, rol=\"INEXISTENTE\"]"
        ));
        assertNotNull(invalidRole.getError());
        assertTrue(invalidRole.getError().contains("Role not found with name: 'INEXISTENTE'"));

        ResponseDTO invalidCategory = analyzer.dispatch(Lexer.parse(
                "INSERT_USUARIO[nombre=\"Ana\", apellido=\"Paz\", correo=\"ana@uagrm.edu.bo\", sesion=false, rol=\"ESTUDIANTE\", categoria=[99]]"
        ));
        assertNotNull(invalidCategory.getError());
        assertTrue(invalidCategory.getError().contains("Category not found with id: 99"));
    }

    private LexicalAnalyzer buildAnalyzer() {
        InMemoryCategoryRepo categoryRepo = new InMemoryCategoryRepo();
        InMemoryPriorityRepo priorityRepo = new InMemoryPriorityRepo();
        InMemoryRoleRepo roleRepo = new InMemoryRoleRepo();
        InMemoryUserRepo userRepo = new InMemoryUserRepo();

        CategoryService categoryService = new CategoryService(categoryRepo);
        PriorityService priorityService = new PriorityService(priorityRepo);
        RoleService roleService = new RoleService(roleRepo);
        UserService userService = new UserService(userRepo, roleService, categoryService, priorityService);

        return new LexicalAnalyzer(
                categoryService,
                priorityService,
                roleService,
                userService,
                new SMTPService(null),
                () -> null
        );
    }

    private static class InMemoryRoleRepo extends RoleRepository {
        private final List<Role> store;

        InMemoryRoleRepo() {
            super(() -> null);
            Role director = new Role();
            director.setId(1L);
            director.setName("DIRECTOR");
            director.setDescription("Director del sistema");
            director.setInternal(Boolean.TRUE);

            Role student = new Role();
            student.setId(2L);
            student.setName("ESTUDIANTE");
            student.setDescription("Estudiante solicitante");
            student.setInternal(Boolean.FALSE);

            this.store = List.of(director, student);
        }

        @Override
        public List<Role> findAll(Boolean internalFilter) {
            return store.stream()
                    .filter(r -> internalFilter == null || internalFilter.equals(r.getInternal()))
                    .toList();
        }

        @Override
        public Optional<Role> findByNameIgnoreCase(String roleName) {
            return store.stream()
                    .filter(r -> r.getName().equalsIgnoreCase(roleName))
                    .findFirst();
        }
    }

    private static class InMemoryCategoryRepo extends CategoryRepository {
        private final List<Category> store = new ArrayList<>();
        private long nextId = 1L;

        InMemoryCategoryRepo() {
            super(() -> null);
        }

        @Override
        public List<Category> findAll(Boolean activeFilter) {
            return store.stream()
                    .filter(c -> activeFilter == null || activeFilter.equals(c.getActive()))
                    .toList();
        }

        @Override
        public Optional<Category> findById(Long id) {
            return store.stream().filter(c -> c.getId().equals(id)).findFirst();
        }

        @Override
        public List<Category> findByIds(List<Long> ids) {
            return store.stream().filter(c -> ids.contains(c.getId())).toList();
        }

        @Override
        public Optional<Category> findByNameIgnoreCase(String name) {
            return store.stream().filter(c -> c.getName().equalsIgnoreCase(name)).findFirst();
        }

        @Override
        public Category create(Category category) {
            LocalDateTime now = LocalDateTime.now();
            category.setId(nextId++);
            category.setCreatedAt(now);
            category.setUpdatedAt(now);
            store.add(category);
            return category;
        }

        @Override
        public Category update(Category category) {
            category.setUpdatedAt(LocalDateTime.now());
            return category;
        }

        @Override
        public Optional<Category> deactivate(Long id) {
            Optional<Category> found = findById(id);
            found.ifPresent(c -> c.setActive(Boolean.FALSE));
            return found;
        }
    }

    private static class InMemoryPriorityRepo extends PriorityRepository {
        private final List<Priority> store = new ArrayList<>();
        private long nextId = 1L;

        InMemoryPriorityRepo() {
            super(() -> null);
        }

        @Override
        public List<Priority> findAll(Boolean activeFilter) {
            return store.stream()
                    .filter(p -> activeFilter == null || activeFilter.equals(p.getActive()))
                    .sorted(Comparator.comparing(Priority::getWeightLevel).thenComparing(Priority::getId))
                    .toList();
        }

        @Override
        public Optional<Priority> findById(Long id) {
            return store.stream().filter(p -> p.getId().equals(id)).findFirst();
        }

        @Override
        public List<Priority> findByIds(List<Long> ids) {
            return store.stream()
                    .filter(p -> ids.contains(p.getId()))
                    .sorted(Comparator.comparing(Priority::getWeightLevel).thenComparing(Priority::getId))
                    .toList();
        }

        @Override
        public Optional<Priority> findByCodeIgnoreCase(String code) {
            return store.stream().filter(p -> p.getCode().equalsIgnoreCase(code)).findFirst();
        }

        @Override
        public Priority create(Priority priority) {
            LocalDateTime now = LocalDateTime.now();
            priority.setId(nextId++);
            priority.setCreatedAt(now);
            priority.setUpdatedAt(now);
            store.add(priority);
            return priority;
        }

        @Override
        public Priority update(Priority priority) {
            priority.setUpdatedAt(LocalDateTime.now());
            return priority;
        }

        @Override
        public Optional<Priority> deactivate(Long id) {
            Optional<Priority> found = findById(id);
            found.ifPresent(p -> p.setActive(Boolean.FALSE));
            return found;
        }
    }

    private static class InMemoryUserRepo extends UserRepository {
        private final List<User> store = new ArrayList<>();
        private long nextId = 1L;

        InMemoryUserRepo() {
            super(() -> null);
        }

        @Override
        public List<User> findAll(Boolean activeFilter) {
            return store.stream()
                    .filter(u -> activeFilter == null || activeFilter.equals(u.getActive()))
                    .toList();
        }

        @Override
        public Optional<User> findById(Long id) {
            return store.stream().filter(u -> u.getId().equals(id)).findFirst();
        }

        @Override
        public Optional<User> findByEmailIgnoreCase(String email) {
            return store.stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public User create(User user) {
            LocalDateTime now = LocalDateTime.now();
            user.setId(nextId++);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            store.add(user);
            return user;
        }

        @Override
        public User update(User user) {
            user.setUpdatedAt(LocalDateTime.now());
            return user;
        }

        @Override
        public Optional<User> deactivate(Long id) {
            Optional<User> found = findById(id);
            found.ifPresent(u -> u.setActive(Boolean.FALSE));
            return found;
        }
    }
}
