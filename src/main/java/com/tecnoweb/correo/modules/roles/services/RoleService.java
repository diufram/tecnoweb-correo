package com.tecnoweb.correo.modules.roles.services;

import com.tecnoweb.correo.modules.roles.repositories.RoleRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class RoleService {

    public static final String LIST_SIGNATURE = "LIST_ROLES[] or LIST_ROLES[es_interno: boolean]";

    private static final String[] HEADERS = {
            "ID", "Name", "Description", "Internal", "Created At", "Updated At"
    };

    private final RoleRepository roleRepository;

    public RoleService() {
        this(new RoleRepository());
    }

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Optional<Role> findByNameIgnoreCase(String roleName) {
        return roleRepository.findByNameIgnoreCase(roleName);
    }

    public List<Role> findAllRoles() {
        return roleRepository.findAll(null);
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("es_interno"), LIST_SIGNATURE);
            Boolean internalFilter = CommandInputValidator.optionalBoolean(command, "es_interno", LIST_SIGNATURE);
            List<Role> roles = roleRepository.findAll(internalFilter);
            String title = resolveListTitle(internalFilter);
            if (roles.isEmpty()) {
                return new ResponseDTO(title, new String[0][0], null);
            }
            return new ResponseDTO(title, toTable(roles), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private String resolveListTitle(Boolean internalFilter) {
        if (internalFilter == null) {
            return "System Roles";
        }
        return internalFilter ? "Internal Roles" : "External Roles";
    }

    private String[][] toTable(List<Role> roles) {
        String[][] rows = new String[roles.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < roles.size(); i++) {
            Role role = roles.get(i);
            rows[i + 1] = new String[] {
                    role.getId() == null ? "" : String.valueOf(role.getId()),
                    CommandInputValidator.nullSafe(role.getName()),
                    CommandInputValidator.nullSafe(role.getDescription()),
                    String.valueOf(Boolean.TRUE.equals(role.getInternal())),
                    CommandInputValidator.formatTimestamp(role.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(role.getUpdatedAt())
            };
        }
        return rows;
    }
}
