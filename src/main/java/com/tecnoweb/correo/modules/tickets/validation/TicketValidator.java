package com.tecnoweb.correo.modules.tickets.validation;

import com.tecnoweb.correo.modules.tickets.dto.CreateTicketDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;

/**
 * Validates input DTOs for the tickets module.
 */
public final class TicketValidator {

    public static final int MAX_SUBJECT_LENGTH = 200;

    private TicketValidator() {
    }

    public static void validateCreate(CreateTicketDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("CreateTicketDTO cannot be null.");
        }
        CommandInputValidator.requirePositiveId(dto.getSolicitanteId(), "solicitanteId");
        if (dto.getTecnicoAsignadoId() != null) {
            CommandInputValidator.requirePositiveId(dto.getTecnicoAsignadoId(), "tecnicoAsignadoId");
        }
        CommandInputValidator.requirePositiveId(dto.getPrioridadId(), "prioridadId");

        if (dto.getCategoriaIds() == null || dto.getCategoriaIds().isEmpty()) {
            throw new IllegalArgumentException(
                    "Field 'categoriaIds' is required and must contain at least one category ID.");
        }
        for (Long categoryId : dto.getCategoriaIds()) {
            CommandInputValidator.requirePositiveId(categoryId, "categoriaIds");
        }

        if (dto.getAsunto() == null || dto.getAsunto().isBlank()) {
            throw new IllegalArgumentException("Field 'asunto' is required and cannot be empty.");
        }
        if (dto.getAsunto().trim().length() > MAX_SUBJECT_LENGTH) {
            throw new IllegalArgumentException(
                    "Field 'asunto' exceeds maximum length of " + MAX_SUBJECT_LENGTH + " characters.");
        }

        if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("Field 'descripcion' is required and cannot be empty.");
        }
    }
}
