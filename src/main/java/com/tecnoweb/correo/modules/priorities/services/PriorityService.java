package com.tecnoweb.correo.modules.priorities.services;

import com.tecnoweb.correo.modules.priorities.repositories.PriorityRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class PriorityService {

    public static final int MAX_NAME_LENGTH = 50;
    public static final int MAX_CODE_LENGTH = 20;
    public static final String LIST_SIGNATURE = "LIST_PRIORIDAD[] or LIST_PRIORIDAD[activo: boolean] or LIST_PRIORIDAD[todos: boolean]";
    public static final String SHOW_SIGNATURE = "SHOW_PRIORIDAD[id: int]";
    public static final String INSERT_SIGNATURE = "INSERT_PRIORIDAD[nombre: string, codigo: string, peso: int, horas: int]";
    public static final String UPDATE_SIGNATURE = "UPDATE_PRIORIDAD[id: int, nombre: string, codigo: string, peso: int, horas: int, activo?: boolean]";
    public static final String DELETE_SIGNATURE = "DELETE_PRIORIDAD[id: int]";

    private static final String[] HEADERS = {
            "ID", "Name", "Code", "Weight Level", "SLA Hours", "Active", "Created At", "Updated At"
    };

    private final PriorityRepository priorityRepository;

    public PriorityService() {
        this(new PriorityRepository());
    }

    public PriorityService(PriorityRepository priorityRepository) {
        this.priorityRepository = priorityRepository;
    }

    public Optional<Priority> findById(Long id) {
        return priorityRepository.findById(id);
    }

    public List<Priority> findByIds(List<Long> ids) {
        return priorityRepository.findByIds(ids);
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            Boolean activeFilter = CommandInputValidator.parseActiveFilter(command, LIST_SIGNATURE);
            List<Priority> priorities = priorityRepository.findAll(activeFilter);
            String title = resolveListTitle(activeFilter);
            if (priorities.isEmpty()) {
                return new ResponseDTO(title, new String[0][0], null);
            }
            return new ResponseDTO(title, toTable(priorities), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO show(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), SHOW_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", SHOW_SIGNATURE);
            Optional<Priority> priority = priorityRepository.findById(id);
            if (priority.isEmpty()) {
                return CommandInputValidator.errorResponse("Priority not found with id: " + id);
            }
            return new ResponseDTO("Priority Details", toTable(List.of(priority.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO create(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(
                    command,
                    Set.of("nombre", "codigo", "peso", "horas"),
                    INSERT_SIGNATURE);
            String name = CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, INSERT_SIGNATURE);
            String code = CommandInputValidator.requireString(command, "codigo", MAX_CODE_LENGTH, INSERT_SIGNATURE);
            int weightLevel = CommandInputValidator.requirePositiveInt(command, "peso", INSERT_SIGNATURE);
            int slaResolutionHours = CommandInputValidator.requirePositiveInt(command, "horas", INSERT_SIGNATURE);

            Optional<Priority> duplicate = priorityRepository.findByCodeIgnoreCase(code);
            if (duplicate.isPresent()) {
                return CommandInputValidator.errorResponse("A priority already exists with code: " + code);
            }

            Priority priority = new Priority();
            priority.setName(name);
            priority.setCode(code);
            priority.setWeightLevel(weightLevel);
            priority.setSlaResolutionHours(slaResolutionHours);
            priority.setActive(Boolean.TRUE);

            Priority created = priorityRepository.create(priority);
            return new ResponseDTO("Priority Created", toTable(List.of(created)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO update(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(
                    command,
                    Set.of("id", "nombre", "codigo", "peso", "horas", "activo"),
                    UPDATE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", UPDATE_SIGNATURE);
            Optional<Priority> existingOpt = priorityRepository.findById(id);
            if (existingOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("Priority not found with id: " + id);
            }

            String name = CommandInputValidator.requireString(command, "nombre", MAX_NAME_LENGTH, UPDATE_SIGNATURE);
            String code = CommandInputValidator.requireString(command, "codigo", MAX_CODE_LENGTH, UPDATE_SIGNATURE);
            int weightLevel = CommandInputValidator.requirePositiveInt(command, "peso", UPDATE_SIGNATURE);
            int slaResolutionHours = CommandInputValidator.requirePositiveInt(command, "horas", UPDATE_SIGNATURE);

            Optional<Priority> duplicate = priorityRepository.findByCodeIgnoreCase(code);
            if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
                return CommandInputValidator.errorResponse("Another priority already uses code: " + code);
            }

            Priority existing = existingOpt.get();
            existing.setName(name);
            existing.setCode(code);
            existing.setWeightLevel(weightLevel);
            existing.setSlaResolutionHours(slaResolutionHours);

            Boolean active = CommandInputValidator.optionalBoolean(command, "activo", UPDATE_SIGNATURE);
            if (active != null) {
                existing.setActive(active);
            }

            Priority updated = priorityRepository.update(existing);
            return new ResponseDTO("Priority Updated", toTable(List.of(updated)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO deactivate(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), DELETE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", DELETE_SIGNATURE);
            Optional<Priority> deactivated = priorityRepository.deactivate(id);
            if (deactivated.isEmpty()) {
                return CommandInputValidator.errorResponse("Priority not found with id: " + id);
            }
            return new ResponseDTO("Priority Deactivated", toTable(List.of(deactivated.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private String resolveListTitle(Boolean activeFilter) {
        if (activeFilter == null) {
            return "All Priorities";
        }
        return activeFilter ? "Active Priorities" : "Inactive Priorities";
    }

    private String[][] toTable(List<Priority> priorities) {
        String[][] rows = new String[priorities.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < priorities.size(); i++) {
            Priority priority = priorities.get(i);
            rows[i + 1] = new String[] {
                    priority.getId() == null ? "" : String.valueOf(priority.getId()),
                    CommandInputValidator.nullSafe(priority.getName()),
                    CommandInputValidator.nullSafe(priority.getCode()),
                    priority.getWeightLevel() == null ? "" : String.valueOf(priority.getWeightLevel()),
                    priority.getSlaResolutionHours() == null ? "" : String.valueOf(priority.getSlaResolutionHours()),
                    String.valueOf(Boolean.TRUE.equals(priority.getActive())),
                    CommandInputValidator.formatTimestamp(priority.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(priority.getUpdatedAt())
            };
        }
        return rows;
    }
}
