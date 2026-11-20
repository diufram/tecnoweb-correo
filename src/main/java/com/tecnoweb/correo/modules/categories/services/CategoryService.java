package com.tecnoweb.correo.modules.categories.services;

import com.tecnoweb.correo.modules.categories.repositories.CategoryRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class CategoryService {

    public static final int MAX_NAME_LENGTH = 100;
    public static final String LIST_SIGNATURE = "LIST_CATEGORIA[] or LIST_CATEGORIA[activo: boolean] or LIST_CATEGORIA[todos: boolean]";
    public static final String SHOW_SIGNATURE = "SHOW_CATEGORIA[id: int]";
    public static final String INSERT_SIGNATURE = "INSERT_CATEGORIA[nombre: string, descripcion?: string]";
    public static final String UPDATE_SIGNATURE = "UPDATE_CATEGORIA[id: int, nombre: string, descripcion?: string, activo?: boolean]";
    public static final String DELETE_SIGNATURE = "DELETE_CATEGORIA[id: int]";

    private static final String[] HEADERS = { "ID", "Name", "Description", "Active", "Created At", "Updated At" };

    private final CategoryRepository categoryRepository;

    public CategoryService() {
        this(new CategoryRepository());
    }

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<Category> findByIds(List<Long> ids) {
        return categoryRepository.findByIds(ids);
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            Boolean activeFilter = CommandInputValidator.parseActiveFilter(command, LIST_SIGNATURE);
            List<Category> categories = categoryRepository.findAll(activeFilter);
            String title = resolveListTitle(activeFilter);
            if (categories.isEmpty()) {
                return new ResponseDTO(title, new String[0][0], null);
            }
            return new ResponseDTO(title, toTable(categories), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO show(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), SHOW_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", SHOW_SIGNATURE);
            Optional<Category> category = categoryRepository.findById(id);
            if (category.isEmpty()) {
                return CommandInputValidator.errorResponse("Category not found with id: " + id);
            }
            return new ResponseDTO("Category Details", toTable(List.of(category.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO create(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("nombre", "descripcion"), INSERT_SIGNATURE);
            String name = CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, INSERT_SIGNATURE);
            String description = CommandInputValidator.optionalString(command, "descripcion", INSERT_SIGNATURE);

            Optional<Category> duplicate = categoryRepository.findByNameIgnoreCase(name);
            if (duplicate.isPresent()) {
                return CommandInputValidator.errorResponse("A category already exists with name: " + name);
            }

            Category category = new Category();
            category.setName(name);
            category.setDescription(description);
            category.setActive(Boolean.TRUE);

            Category created = categoryRepository.create(category);
            return new ResponseDTO("Category Created", toTable(List.of(created)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO update(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(
                    command,
                    Set.of("id", "nombre", "descripcion", "activo"),
                    UPDATE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", UPDATE_SIGNATURE);
            Optional<Category> existingOpt = categoryRepository.findById(id);
            if (existingOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("Category not found with id: " + id);
            }

            String name = CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, UPDATE_SIGNATURE);
            Optional<Category> duplicate = categoryRepository.findByNameIgnoreCase(name);
            if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
                return CommandInputValidator.errorResponse("Another category already uses name: " + name);
            }

            Category existing = existingOpt.get();
            existing.setName(name);
            if (command.hasParam("descripcion")) {
                existing.setDescription(CommandInputValidator.optionalString(command, "descripcion", UPDATE_SIGNATURE));
            }
            Boolean active = CommandInputValidator.optionalBoolean(command, "activo", UPDATE_SIGNATURE);
            if (active != null) {
                existing.setActive(active);
            }

            Category updated = categoryRepository.update(existing);
            return new ResponseDTO("Category Updated", toTable(List.of(updated)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO deactivate(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), DELETE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", DELETE_SIGNATURE);
            Optional<Category> deactivated = categoryRepository.deactivate(id);
            if (deactivated.isEmpty()) {
                return CommandInputValidator.errorResponse("Category not found with id: " + id);
            }
            return new ResponseDTO("Category Deactivated", toTable(List.of(deactivated.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private String resolveListTitle(Boolean activeFilter) {
        if (activeFilter == null) {
            return "All Categories";
        }
        return activeFilter ? "Active Categories" : "Inactive Categories";
    }

    private String[][] toTable(List<Category> categories) {
        String[][] rows = new String[categories.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < categories.size(); i++) {
            Category category = categories.get(i);
            rows[i + 1] = new String[] {
                    category.getId() == null ? "" : String.valueOf(category.getId()),
                    CommandInputValidator.nullSafe(category.getName()),
                    CommandInputValidator.nullSafe(category.getDescription()),
                    String.valueOf(Boolean.TRUE.equals(category.getActive())),
                    CommandInputValidator.formatTimestamp(category.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(category.getUpdatedAt())
            };
        }
        return rows;
    }
}
