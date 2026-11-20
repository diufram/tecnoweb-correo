package com.tecnoweb.correo.modules.users.services;

import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class UserService {

    public static final int MAX_NAME_LENGTH = 100;
    public static final int MAX_LAST_NAME_LENGTH = 100;
    public static final int MAX_EMAIL_LENGTH = 150;
    public static final int MAX_ROLE_NAME_LENGTH = 50;

    public static final String LIST_SIGNATURE = "LIST_USUARIO[] or LIST_USUARIO[activo: boolean] or LIST_USUARIO[todos: boolean]";
    public static final String SHOW_SIGNATURE = "SHOW_USUARIO[id: int]";
    public static final String INSERT_SIGNATURE = "INSERT_USUARIO[nombre: string, apellido: string, correo: string, sesion: boolean, rol: string, moodle_user_id?: int, categoria?: int[], prioridad?: int[]]";
    public static final String UPDATE_SIGNATURE = "UPDATE_USUARIO[id: int, nombre?: string, apellido?: string, correo?: string, sesion?: boolean, rol?: string, moodle_user_id?: int, categoria?: int[], prioridad?: int[], activo?: boolean]";
    public static final String DELETE_SIGNATURE = "DELETE_USUARIO[id: int]";

    public static final Set<String> INSERT_ALLOWED_KEYS = Set.of(
            "nombre", "apellido", "correo", "sesion", "session", "rol",
            "moodle_user_id", "categoria", "categorias", "prioridad", "prioridades");

    public static final Set<String> UPDATE_ALLOWED_KEYS = Set.of(
            "id", "nombre", "apellido", "correo", "sesion", "session", "rol",
            "moodle_user_id", "categoria", "categorias", "prioridad", "prioridades", "activo");

    private static final String[] HEADERS = {
            "ID",
            "Name",
            "Last Name",
            "Email",
            "Role",
            "Session",
            "Moodle ID",
            "Categories",
            "Priorities",
            "Active",
            "Created At",
            "Updated At"
    };

    private final UserRepository userRepository;
    private final RoleService roleService;
    private final CategoryService categoryService;
    private final PriorityService priorityService;

    public UserService() {
        this(new UserRepository(), new RoleService(), new CategoryService(), new PriorityService());
    }

    public UserService(UserRepository userRepository) {
        this(userRepository, new RoleService(), new CategoryService(), new PriorityService());
    }

    public UserService(
            UserRepository userRepository,
            RoleService roleService,
            CategoryService categoryService,
            PriorityService priorityService) {
        this.userRepository = userRepository;
        this.roleService = roleService;
        this.categoryService = categoryService;
        this.priorityService = priorityService;
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(email.trim());
    }

    public Optional<User> findActiveByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findActiveByEmailIgnoreCase(email.trim())
                .filter(u -> Boolean.TRUE.equals(u.getActive()));
    }

    public Optional<User> findActiveInternalByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findActiveInternalByEmailIgnoreCase(email.trim())
                .filter(u -> Boolean.TRUE.equals(u.getActive())
                        && u.getRole() != null
                        && Boolean.TRUE.equals(u.getRole().getInternal()));
    }

    public List<User> findActiveDirectors() {
        return userRepository.findActiveDirectors();
    }

    public List<User> findActiveDirectorsWithCompetencies() {
        return userRepository.findActiveDirectorsWithCompetencies();
    }

    public List<User> findActiveSupportUsersWithCompetencies() {
        return userRepository.findActiveSupportUsersWithCompetencies();
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            Boolean activeFilter = CommandInputValidator.parseActiveFilter(command, LIST_SIGNATURE);
            List<User> users = userRepository.findAll(activeFilter);
            String title = resolveListTitle(activeFilter);
            if (users.isEmpty()) {
                return new ResponseDTO(title, new String[0][0], null);
            }
            return new ResponseDTO(title, toTable(users), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO show(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), SHOW_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", SHOW_SIGNATURE);
            Optional<User> user = userRepository.findById(id);
            if (user.isEmpty()) {
                return CommandInputValidator.errorResponse("User not found with id: " + id);
            }
            return new ResponseDTO("User Details", toTable(List.of(user.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO create(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, INSERT_ALLOWED_KEYS, INSERT_SIGNATURE);
            String name = CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, INSERT_SIGNATURE);
            String lastName = CommandInputValidator.requireString(command, "apellido", MAX_LAST_NAME_LENGTH,
                    INSERT_SIGNATURE);
            String email = CommandInputValidator.requireEmail(command, "correo", MAX_EMAIL_LENGTH, INSERT_SIGNATURE);
            boolean session = CommandInputValidator.requireBooleanAlias(command, "sesion", "session", INSERT_SIGNATURE);
            String roleName = CommandInputValidator.requireString(command, "rol", MAX_ROLE_NAME_LENGTH,
                    INSERT_SIGNATURE);
            Long moodleUserId = CommandInputValidator.optionalPositiveLong(command, "moodle_user_id", INSERT_SIGNATURE);
            List<Long> categoryIds = CommandInputValidator.optionalPositiveLongListAlias(
                    command, "categoria", "categorias", INSERT_SIGNATURE);
            List<Long> priorityIds = CommandInputValidator.optionalPositiveLongListAlias(
                    command, "prioridad", "prioridades", INSERT_SIGNATURE);

            Optional<User> duplicateEmail = userRepository.findByEmailIgnoreCase(email);
            if (duplicateEmail.isPresent()) {
                return CommandInputValidator.errorResponse("A user already exists with email: " + email);
            }

            Role role = resolveRole(roleName);
            Set<Category> categories = resolveCategories(categoryIds);
            Set<Priority> priorities = resolvePriorities(priorityIds);

            User user = new User();
            user.setName(name);
            user.setLastName(lastName);
            user.setEmail(email);
            user.setSession(session);
            user.setRole(role);
            user.setMoodleUserId(moodleUserId);
            user.setActive(Boolean.TRUE);
            user.setCategories(categories);
            user.setPriorities(priorities);

            User created = userRepository.create(user);
            return new ResponseDTO("User Created", toTable(List.of(created)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO update(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, UPDATE_ALLOWED_KEYS, UPDATE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", UPDATE_SIGNATURE);
            Optional<User> existingOpt = userRepository.findById(id);
            if (existingOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("User not found with id: " + id);
            }

            String name = command.hasParam("nombre")
                    ? CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, UPDATE_SIGNATURE)
                    : null;
            String lastName = command.hasParam("apellido")
                    ? CommandInputValidator.requireString(command, "apellido", MAX_LAST_NAME_LENGTH, UPDATE_SIGNATURE)
                    : null;
            String email = command.hasParam("correo")
                    ? CommandInputValidator.requireEmail(command, "correo", MAX_EMAIL_LENGTH, UPDATE_SIGNATURE)
                    : null;
            Boolean session = CommandInputValidator.optionalBooleanAlias(
                    command, "sesion", "session", UPDATE_SIGNATURE);
            String roleName = command.hasParam("rol")
                    ? CommandInputValidator.requireString(command, "rol", MAX_ROLE_NAME_LENGTH, UPDATE_SIGNATURE)
                    : null;
            Long moodleUserId = CommandInputValidator.optionalPositiveLong(command, "moodle_user_id", UPDATE_SIGNATURE);
            List<Long> categoryIds = CommandInputValidator.optionalPositiveLongListAlias(
                    command, "categoria", "categorias", UPDATE_SIGNATURE);
            List<Long> priorityIds = CommandInputValidator.optionalPositiveLongListAlias(
                    command, "prioridad", "prioridades", UPDATE_SIGNATURE);
            Boolean active = CommandInputValidator.optionalBoolean(command, "activo", UPDATE_SIGNATURE);

            if (email != null) {
                Optional<User> duplicateEmail = userRepository.findByEmailIgnoreCase(email);
                if (duplicateEmail.isPresent() && !duplicateEmail.get().getId().equals(id)) {
                    return CommandInputValidator.errorResponse("Another user already uses email: " + email);
                }
            }

            User existing = existingOpt.get();
            if (name != null) {
                existing.setName(name);
            }
            if (lastName != null) {
                existing.setLastName(lastName);
            }
            if (email != null) {
                existing.setEmail(email);
            }
            if (session != null) {
                existing.setSession(session);
            }
            if (roleName != null) {
                existing.setRole(resolveRole(roleName));
            }
            if (command.hasParam("moodle_user_id")) {
                existing.setMoodleUserId(moodleUserId);
            }
            if (command.hasParam("categoria") || command.hasParam("categorias")) {
                existing.setCategories(resolveCategories(categoryIds));
            }
            if (command.hasParam("prioridad") || command.hasParam("prioridades")) {
                existing.setPriorities(resolvePriorities(priorityIds));
            }
            if (active != null) {
                existing.setActive(active);
            }

            User updated = userRepository.update(existing);
            return new ResponseDTO("User Updated", toTable(List.of(updated)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO deactivate(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), DELETE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", DELETE_SIGNATURE);
            Optional<User> deactivated = userRepository.deactivate(id);
            if (deactivated.isEmpty()) {
                return CommandInputValidator.errorResponse("User not found with id: " + id);
            }
            return new ResponseDTO("User Deactivated", toTable(List.of(deactivated.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private Role resolveRole(String roleName) {
        Optional<Role> roleOpt = roleService.findByNameIgnoreCase(roleName);
        if (roleOpt.isPresent()) {
            return roleOpt.get();
        }
        String availableRoles = roleService.findAllRoles().stream()
                .map(Role::getName)
                .collect(Collectors.joining(", "));
        String suffix = availableRoles.isBlank() ? "" : " Available roles: [" + availableRoles + "].";
        throw new IllegalArgumentException("Role not found with name: '" + roleName + "'." + suffix);
    }

    private Set<Category> resolveCategories(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Long> distinctIds = categoryIds.stream().distinct().toList();
        List<Category> found = categoryService.findByIds(distinctIds);
        Map<Long, Category> byId = found.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        Set<Category> ordered = new LinkedHashSet<>();
        for (Long id : distinctIds) {
            Category category = byId.get(id);
            if (category == null) {
                throw new IllegalArgumentException("Category not found with id: " + id);
            }
            ordered.add(category);
        }
        return ordered;
    }

    private Set<Priority> resolvePriorities(List<Long> priorityIds) {
        if (priorityIds == null || priorityIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        List<Long> distinctIds = priorityIds.stream().distinct().toList();
        List<Priority> found = priorityService.findByIds(distinctIds);
        Map<Long, Priority> byId = found.stream()
                .collect(Collectors.toMap(Priority::getId, Function.identity()));

        Set<Priority> ordered = new LinkedHashSet<>();
        for (Long id : distinctIds) {
            Priority priority = byId.get(id);
            if (priority == null) {
                throw new IllegalArgumentException("Priority not found with id: " + id);
            }
            ordered.add(priority);
        }
        return ordered;
    }

    private String resolveListTitle(Boolean activeFilter) {
        if (activeFilter == null) {
            return "All Users";
        }
        return activeFilter ? "Active Users" : "Inactive Users";
    }

    private String[][] toTable(List<User> users) {
        String[][] rows = new String[users.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            String roleName = user.getRole() == null ? "-" : CommandInputValidator.nullSafe(user.getRole().getName());
            String categoryNames = formatCategoryNames(user.getCategories());
            String priorityNames = formatPriorityNames(user.getPriorities());

            rows[i + 1] = new String[] {
                    user.getId() == null ? "" : String.valueOf(user.getId()),
                    CommandInputValidator.nullSafe(user.getName()),
                    CommandInputValidator.nullSafe(user.getLastName()),
                    CommandInputValidator.nullSafe(user.getEmail()),
                    roleName,
                    String.valueOf(Boolean.TRUE.equals(user.getSession())),
                    user.getMoodleUserId() == null ? "-" : String.valueOf(user.getMoodleUserId()),
                    categoryNames,
                    priorityNames,
                    String.valueOf(Boolean.TRUE.equals(user.getActive())),
                    CommandInputValidator.formatTimestamp(user.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(user.getUpdatedAt())
            };
        }
        return rows;
    }

    private String formatCategoryNames(Set<Category> categories) {
        if (categories == null || categories.isEmpty()) {
            return "-";
        }
        String joined = categories.stream()
                .map(Category::getName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isBlank() ? "-" : joined;
    }

    private String formatPriorityNames(Set<Priority> priorities) {
        if (priorities == null || priorities.isEmpty()) {
            return "-";
        }
        String joined = priorities.stream()
                .map(Priority::getName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isBlank() ? "-" : joined;
    }
}
