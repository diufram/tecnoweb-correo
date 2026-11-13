package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Validates sender authorization, verifies command syntax/types against the
 * PostgreSQL schema,
 * and dispatches mail commands directly to domain services.
 */
public class LexicalAnalyzer {

    private static final String LOG_SOURCE = "ANALYZER";

    private final CategoryService categoryService;
    private final PriorityService priorityService;
    private final SMTPService smtpService;
    private final Supplier<EntityManager> entityManagerSupplier;
    private final Map<String, Function<CommandDTO, ResponseDTO>> commandHandlers;

    public LexicalAnalyzer() {
        this(
                new CategoryService(),
                new PriorityService(),
                new SMTPService(),
                HibernateUtil::getEntityManager);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this.categoryService = categoryService;
        this.priorityService = priorityService;
        this.smtpService = smtpService;
        this.entityManagerSupplier = entityManagerSupplier;
        this.commandHandlers = Map.of(
                "LIST_CATEGORIA", categoryService::list,
                "SHOW_CATEGORIA", categoryService::show,
                "INSERT_CATEGORIA", categoryService::create,
                "UPDATE_CATEGORIA", categoryService::update,
                "DELETE_CATEGORIA", categoryService::deactivate,
                "LIST_PRIORIDAD", priorityService::list,
                "SHOW_PRIORIDAD", priorityService::show,
                "INSERT_PRIORIDAD", priorityService::create,
                "UPDATE_PRIORIDAD", priorityService::update,
                "DELETE_PRIORIDAD", priorityService::deactivate);
    }

    public boolean isAuthorizedSender(String senderEmail) {
        if (senderEmail == null || senderEmail.isBlank()) {
            return false;
        }
        EntityManager em = entityManagerSupplier.get();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email) AND u.active = true",
                    Long.class)
                    .setParameter("email", senderEmail.trim())
                    .getSingleResult();
            return count != null && count > 0L;
        } finally {
            em.close();
        }
    }

    public void processMailSubject(String senderEmail, String rawSubject) {
        if (senderEmail == null || senderEmail.isBlank()) {
            AppLogger.warning(LOG_SOURCE, "Ignored email without sender address");
            return;
        }

        if (!isAuthorizedSender(senderEmail)) {
            AppLogger.warning(LOG_SOURCE, "Unauthorized sender rejected: " + senderEmail);
            smtpService.sendUnauthorized(senderEmail);
            return;
        }

        CommandDTO parsed;
        try {
            parsed = Lexer.parse(rawSubject);
        } catch (LexerException ex) {
            AppLogger.warning(LOG_SOURCE, "Syntax error from " + senderEmail + ": " + ex.getMessage());
            smtpService.sendInvalidCommand(senderEmail, rawSubject, ex.getMessage());
            return;
        }

        if ("HELP".equals(parsed.getCommand())) {
            if (parsed.getParameterCount() != 0) {
                smtpService.sendErrorText(senderEmail, "HELP[] does not accept parameters.");
                return;
            }
            AppLogger.info(LOG_SOURCE, "Sending command help to " + senderEmail);
            smtpService.sendHelp(senderEmail);
            return;
        }

        if (!isSupportedCommand(parsed.getCommand())) {
            AppLogger.warning(LOG_SOURCE, "Unknown command '" + parsed.getCommand() + "' from " + senderEmail);
            smtpService.sendInvalidCommand(
                    senderEmail,
                    rawSubject,
                    "Unknown command '" + parsed.getCommand() + "'. Use HELP[] to list valid commands.");
            return;
        }

        try {
            ResponseDTO schemaError = validateSchemaTypes(parsed);
            if (schemaError != null) {
                AppLogger.warning(LOG_SOURCE,
                        "Schema validation failed for " + parsed.getCommand() + ": " + schemaError.getError());
                smtpService.sendResponse(senderEmail, schemaError);
                return;
            }

            ResponseDTO response = dispatch(parsed);
            AppLogger.info(LOG_SOURCE, "Executed command " + parsed.getCommand() + " for " + senderEmail);
            smtpService.sendResponse(senderEmail, response);
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "Unexpected error running " + parsed.getCommand() + ": " + ex.getMessage());
            smtpService.sendErrorText(senderEmail, "Unexpected system error: " + ex.getMessage());
        }
    }

    public boolean isSupportedCommand(String commandName) {
        return "HELP".equals(commandName) || commandHandlers.containsKey(commandName);
    }

    /**
     * Validates command existence, allowed keys, and parameter types against the
     * PostgreSQL schema.
     *
     * @return {@code null} when valid, or an error {@link ResponseDTO} describing
     *         the expected format.
     */
    public ResponseDTO validateSchemaTypes(CommandDTO command) {
        if (command == null || !isSupportedCommand(command.getCommand())) {
            String name = command == null ? "" : command.getCommand();
            return CommandInputValidator
                    .errorResponse("Unknown command '" + name + "'. Use HELP[] to see supported commands.");
        }

        String cmd = command.getCommand();
        try {
            switch (cmd) {
                case "HELP" -> {
                    if (command.getParameterCount() != 0) {
                        return CommandInputValidator.errorResponse("HELP[] does not accept parameters.");
                    }
                }
                case "LIST_CATEGORIA" ->
                    CommandInputValidator.parseActiveFilter(command, CategoryService.LIST_SIGNATURE);
                case "LIST_PRIORIDAD" ->
                    CommandInputValidator.parseActiveFilter(command, PriorityService.LIST_SIGNATURE);
                case "SHOW_CATEGORIA" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), CategoryService.SHOW_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", CategoryService.SHOW_SIGNATURE);
                }
                case "DELETE_CATEGORIA" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), CategoryService.DELETE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", CategoryService.DELETE_SIGNATURE);
                }
                case "SHOW_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), PriorityService.SHOW_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", PriorityService.SHOW_SIGNATURE);
                }
                case "DELETE_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), PriorityService.DELETE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", PriorityService.DELETE_SIGNATURE);
                }
                case "INSERT_CATEGORIA" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("nombre", "descripcion"),
                            CategoryService.INSERT_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            CategoryService.MAX_NAME_LENGTH,
                            CategoryService.INSERT_SIGNATURE);
                    CommandInputValidator.optionalString(command, "descripcion", CategoryService.INSERT_SIGNATURE);
                }
                case "UPDATE_CATEGORIA" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "nombre", "descripcion", "activo"),
                            CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            CategoryService.MAX_NAME_LENGTH,
                            CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalString(command, "descripcion", CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "activo", CategoryService.UPDATE_SIGNATURE);
                }
                case "INSERT_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("nombre", "codigo", "peso", "horas"),
                            PriorityService.INSERT_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            PriorityService.MAX_NAME_LENGTH,
                            PriorityService.INSERT_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "codigo",
                            PriorityService.MAX_CODE_LENGTH,
                            PriorityService.INSERT_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "peso", PriorityService.INSERT_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "horas", PriorityService.INSERT_SIGNATURE);
                }
                case "UPDATE_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "nombre", "codigo", "peso", "horas", "activo"),
                            PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            PriorityService.MAX_NAME_LENGTH,
                            PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "codigo",
                            PriorityService.MAX_CODE_LENGTH,
                            PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "peso", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "horas", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "activo", PriorityService.UPDATE_SIGNATURE);
                }
                default -> {
                    return CommandInputValidator.errorResponse("Unknown command '" + cmd + "'.");
                }
            }
            return null;
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO dispatch(CommandDTO command) {
        if (command == null) {
            return CommandInputValidator.errorResponse("Command cannot be null.");
        }
        ResponseDTO schemaError = validateSchemaTypes(command);
        if (schemaError != null) {
            return schemaError;
        }
        if ("HELP".equals(command.getCommand())) {
            return new ResponseDTO("Help Requested", new String[0][0], null);
        }
        Function<CommandDTO, ResponseDTO> handler = commandHandlers.get(command.getCommand());
        if (handler == null) {
            return CommandInputValidator.errorResponse("Unknown command '" + command.getCommand() + "'.");
        }
        return handler.apply(command);
    }
}
