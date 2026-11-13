package com.tecnoweb.correo.shared.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categories.repositories.CategoryRepository;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.repositories.PriorityRepository;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LexicalAnalyzerTest {

    @Test
    void rejectsWrongParameterTypesAndShowsExpectedSignatureWhenMissingFields() {
        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(new InMemoryCategoryRepo()),
                new PriorityService(new InMemoryPriorityRepo()),
                new SMTPService(null),
                () -> null
        );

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
        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(new InMemoryCategoryRepo()),
                new PriorityService(new InMemoryPriorityRepo()),
                new SMTPService(null),
                () -> null
        );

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

    private static class InMemoryCategoryRepo extends CategoryRepository {
        private final List<Category> store = new ArrayList<>();
        private long nextId = 1L;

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
}

