package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.assignments.services.AssignmentService;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.faq.services.BotService;
import com.tecnoweb.correo.modules.faq.services.FaqService;
import com.tecnoweb.correo.modules.metrics.services.MetricsService;
import com.tecnoweb.correo.modules.notifications.services.NotificationService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.reports.services.ReportService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.tickets.services.TicketService;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.IncomingMailMessage;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.Optional;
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
    private final RoleService roleService;
    private final UserService userService;
    private final TicketService ticketService;
    private final AssignmentService assignmentService;
    private final BotService botService;
    private final FaqService faqService;
    private final ConversationService conversationService;
    private final MetricsService metricsService;
    private final ReportService reportService;
    private final NotificationService notificationService;
    private final SMTPService smtpService;
    private final Supplier<EntityManager> entityManagerSupplier;
    private final Map<String, Function<CommandDTO, ResponseDTO>> commandHandlers;

    public LexicalAnalyzer() {
        this(
                new CategoryService(),
                new PriorityService(),
                new RoleService(),
                new UserService(),
                new TicketService(),
                new BotService(),
                new SMTPService(),
                HibernateUtil::getEntityManager);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, new RoleService(), new UserService(), new TicketService(), smtpService,
                entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, new UserService(), new TicketService(), smtpService,
                entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, userService, new TicketService(), smtpService,
                entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, userService, ticketService, new BotService(),
                smtpService, entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            BotService botService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, userService, ticketService, botService,
                new FaqService(), smtpService, entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            BotService botService,
            FaqService faqService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, userService, ticketService, botService,
                faqService, new ConversationService(), smtpService, entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            BotService botService,
            FaqService faqService,
            ConversationService conversationService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(categoryService, priorityService, roleService, userService, ticketService, new AssignmentService(),
                botService, faqService, conversationService, smtpService, entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            AssignmentService assignmentService,
            BotService botService,
            FaqService faqService,
            ConversationService conversationService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(
                categoryService,
                priorityService,
                roleService,
                userService,
                ticketService,
                assignmentService,
                botService,
                faqService,
                conversationService,
                new NotificationService(),
                smtpService,
                entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            AssignmentService assignmentService,
            BotService botService,
            FaqService faqService,
            ConversationService conversationService,
            NotificationService notificationService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this(
                categoryService,
                priorityService,
                roleService,
                userService,
                ticketService,
                assignmentService,
                botService,
                faqService,
                conversationService,
                notificationService,
                new MetricsService(),
                new ReportService(),
                smtpService,
                entityManagerSupplier);
    }

    public LexicalAnalyzer(
            CategoryService categoryService,
            PriorityService priorityService,
            RoleService roleService,
            UserService userService,
            TicketService ticketService,
            AssignmentService assignmentService,
            BotService botService,
            FaqService faqService,
            ConversationService conversationService,
            NotificationService notificationService,
            MetricsService metricsService,
            ReportService reportService,
            SMTPService smtpService,
            Supplier<EntityManager> entityManagerSupplier) {
        this.categoryService = categoryService;
        this.priorityService = priorityService;
        this.roleService = roleService;
        this.userService = userService;
        this.ticketService = ticketService;
        this.assignmentService = assignmentService;
        this.botService = botService;
        this.faqService = faqService;
        this.conversationService = conversationService;
        this.metricsService = metricsService;
        this.reportService = reportService;
        this.notificationService = notificationService != null ? notificationService : new NotificationService();
        this.smtpService = smtpService;
        this.entityManagerSupplier = entityManagerSupplier;
        this.commandHandlers = Map.ofEntries(
                Map.entry("LIST_ROLES", roleService::list),
                Map.entry("LIST_USUARIO", userService::list),
                Map.entry("SHOW_USUARIO", userService::show),
                Map.entry("INSERT_USUARIO", userService::create),
                Map.entry("UPDATE_USUARIO", userService::update),
                Map.entry("DELETE_USUARIO", userService::deactivate),
                Map.entry("LIST_CATEGORIA", categoryService::list),
                Map.entry("SHOW_CATEGORIA", categoryService::show),
                Map.entry("INSERT_CATEGORIA", categoryService::create),
                Map.entry("UPDATE_CATEGORIA", categoryService::update),
                Map.entry("DELETE_CATEGORIA", categoryService::deactivate),
                Map.entry("LIST_PRIORIDAD", priorityService::list),
                Map.entry("SHOW_PRIORIDAD", priorityService::show),
                Map.entry("INSERT_PRIORIDAD", priorityService::create),
                Map.entry("UPDATE_PRIORIDAD", priorityService::update),
                Map.entry("DELETE_PRIORIDAD", priorityService::deactivate),
                Map.entry("LIST_TICKET", ticketService::list),
                Map.entry("SHOW_TICKET", ticketService::show),
                Map.entry("INSERT_TICKET", ticketService::createFromCommand),
                Map.entry("TICKET_RESPONSE", ticketService::respondFromCommand),
                Map.entry("RESOLVER_TICKET", ticketService::resolveFromCommand),
                Map.entry("CERRAR_TICKET", ticketService::closeFromCommand),
                Map.entry("SOLICITAR_REASIGNACION", assignmentService::requestReassignment),
                Map.entry("ASIGNAR_TICKET", assignmentService::assignDirect),
                Map.entry("RESOLVER_REASIGNACION", assignmentService::resolveRequest),
                Map.entry("LIST_ASIGNACION", assignmentService::list),
                Map.entry("LIST_NOTIFICACION", this.notificationService::list),
                Map.entry("BOT_PREGUNTAR", botService::ask),
                Map.entry("BOT_RESUELTO", botService::markResolved),
                Map.entry("LIST_FAQ", faqService::list),
                Map.entry("SHOW_FAQ", faqService::show),
                Map.entry("INSERT_FAQ", faqService::create),
                Map.entry("UPDATE_FAQ", faqService::update),
                Map.entry("DELETE_FAQ", faqService::deactivate),
                Map.entry("LIST_CONVERSACION", conversationService::list),
                Map.entry("AUDITAR_BOT", conversationService::audit),
                Map.entry("METRICAS_FRT", metricsService::frt),
                Map.entry("METRICAS_MTTR", metricsService::mttr),
                Map.entry("REPORTE_TICKETS", reportService::tickets));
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

    public void processIncomingMail(IncomingMailMessage incomingMail) {
        if (incomingMail == null || incomingMail.senderEmail() == null || incomingMail.senderEmail().isBlank()) {
            AppLogger.warning(LOG_SOURCE, "Ignored email without sender address");
            return;
        }

        try {
            Optional<ResponseDTO> ticketReply = ticketService.handleIncomingReply(incomingMail);
            if (ticketReply.isPresent()) {
                AppLogger.info(LOG_SOURCE, "Processed ticket thread reply from " + incomingMail.senderEmail());
                smtpService.sendResponse(incomingMail.senderEmail(), ticketReply.get());
                return;
            }
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "Error handling ticket thread reply: " + ex.getMessage(), ex);
            smtpService.sendErrorText(incomingMail.senderEmail(), "Unexpected system error: " + ex.getMessage());
            return;
        }

        processMailSubject(incomingMail.senderEmail(), incomingMail.subject());
    }

    public void processMailSubject(String senderEmail, String rawSubject) {
        if (senderEmail == null || senderEmail.isBlank()) {
            AppLogger.warning(LOG_SOURCE, "Ignored email without sender address");
            return;
        }

        if (!isAuthorizedSender(senderEmail)) {
            if (isHelpRequest(rawSubject)) {
                AppLogger.info(LOG_SOURCE, "Sending command help to unregistered sender " + senderEmail);
                smtpService.sendHelp(senderEmail);
                return;
            }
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
                AppLogger.warning(LOG_SOURCE, "Command HELP from " + senderEmail + " failed: parameters not accepted");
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

            ResponseDTO response = dispatch(parsed.withSender(senderEmail));
            logCommandOutcome(parsed, senderEmail, response);
            smtpService.sendResponse(senderEmail, response);
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "Unexpected error running " + parsed.getCommand() + ": " + ex.getMessage(), ex);
            smtpService.sendErrorText(senderEmail, "Unexpected system error: " + ex.getMessage());
        }
    }

    static void logCommandOutcome(CommandDTO command, String senderEmail, ResponseDTO response) {
        if (response.getError() != null) {
            AppLogger.warning(LOG_SOURCE,
                    "Command " + command.getCommand() + " from " + senderEmail + " failed: " + response.getError());
            return;
        }
        AppLogger.info(LOG_SOURCE, "Executed command " + command.getCommand() + " for " + senderEmail);
    }

    /** {@code HELP[]} is public: it is answered even to senders not registered in {@code usuario}. */
    private boolean isHelpRequest(String rawSubject) {
        try {
            CommandDTO parsed = Lexer.parse(rawSubject);
            return "HELP".equals(parsed.getCommand()) && parsed.getParameterCount() == 0;
        } catch (LexerException ex) {
            return false;
        }
    }

    public boolean isSupportedCommand(String commandName) {
        return "HELP".equals(commandName) || commandHandlers.containsKey(commandName);
    }

    /**
     * Validates command existence, allowed keys, and parameter types against the PostgreSQL schema.
     *
     * @return {@code null} when valid, or an error {@link ResponseDTO} describing the expected format.
     */
    public ResponseDTO validateSchemaTypes(CommandDTO command) {
        if (command == null || !isSupportedCommand(command.getCommand())) {
            String name = command == null ? "" : command.getCommand();
            return CommandInputValidator.errorResponse("Unknown command '" + name + "'. Use HELP[] to see supported commands.");
        }

        String cmd = command.getCommand();
        try {
            switch (cmd) {
                case "HELP" -> {
                    if (command.getParameterCount() != 0) {
                        return CommandInputValidator.errorResponse("HELP[] does not accept parameters.");
                    }
                }
                case "LIST_ROLES" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("es_interno"), RoleService.LIST_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "es_interno", RoleService.LIST_SIGNATURE);
                }
                case "LIST_USUARIO" ->
                        CommandInputValidator.parseActiveFilter(command, UserService.LIST_SIGNATURE);
                case "SHOW_USUARIO" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), UserService.SHOW_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", UserService.SHOW_SIGNATURE);
                }
                case "DELETE_USUARIO" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), UserService.DELETE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", UserService.DELETE_SIGNATURE);
                }
                case "INSERT_USUARIO" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            UserService.INSERT_ALLOWED_KEYS,
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            UserService.MAX_NAME_LENGTH,
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "apellido",
                            UserService.MAX_LAST_NAME_LENGTH,
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireEmail(
                            command,
                            "correo",
                            UserService.MAX_EMAIL_LENGTH,
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireBooleanAlias(
                            command,
                            "sesion",
                            "session",
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "rol",
                            UserService.MAX_ROLE_NAME_LENGTH,
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.optionalPositiveLong(command, "moodle_user_id", UserService.INSERT_SIGNATURE);
                    CommandInputValidator.optionalPositiveLongListAlias(
                            command,
                            "categoria",
                            "categorias",
                            UserService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.optionalPositiveLongListAlias(
                            command,
                            "prioridad",
                            "prioridades",
                            UserService.INSERT_SIGNATURE
                    );
                }
                case "UPDATE_USUARIO" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            UserService.UPDATE_ALLOWED_KEYS,
                            UserService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", UserService.UPDATE_SIGNATURE);
                    if (command.hasParam("nombre")) {
                        CommandInputValidator.requireString(
                                command,
                                "nombre",
                                UserService.MAX_NAME_LENGTH,
                                UserService.UPDATE_SIGNATURE
                        );
                    }
                    if (command.hasParam("apellido")) {
                        CommandInputValidator.requireString(
                                command,
                                "apellido",
                                UserService.MAX_LAST_NAME_LENGTH,
                                UserService.UPDATE_SIGNATURE
                        );
                    }
                    if (command.hasParam("correo")) {
                        CommandInputValidator.requireEmail(
                                command,
                                "correo",
                                UserService.MAX_EMAIL_LENGTH,
                                UserService.UPDATE_SIGNATURE
                        );
                    }
                    CommandInputValidator.optionalBooleanAlias(
                            command,
                            "sesion",
                            "session",
                            UserService.UPDATE_SIGNATURE
                    );
                    if (command.hasParam("rol")) {
                        CommandInputValidator.requireString(
                                command,
                                "rol",
                                UserService.MAX_ROLE_NAME_LENGTH,
                                UserService.UPDATE_SIGNATURE
                        );
                    }
                    CommandInputValidator.optionalPositiveLong(command, "moodle_user_id", UserService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalPositiveLongListAlias(
                            command,
                            "categoria",
                            "categorias",
                            UserService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.optionalPositiveLongListAlias(
                            command,
                            "prioridad",
                            "prioridades",
                            UserService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.optionalBoolean(command, "activo", UserService.UPDATE_SIGNATURE);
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
                            CategoryService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            CategoryService.MAX_NAME_LENGTH,
                            CategoryService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.optionalString(command, "descripcion", CategoryService.INSERT_SIGNATURE);
                }
                case "UPDATE_CATEGORIA" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "nombre", "descripcion", "activo"),
                            CategoryService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            CategoryService.MAX_NAME_LENGTH,
                            CategoryService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.optionalString(command, "descripcion", CategoryService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "activo", CategoryService.UPDATE_SIGNATURE);
                }
                case "INSERT_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("nombre", "codigo", "peso", "horas"),
                            PriorityService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            PriorityService.MAX_NAME_LENGTH,
                            PriorityService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "codigo",
                            PriorityService.MAX_CODE_LENGTH,
                            PriorityService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveInt(command, "peso", PriorityService.INSERT_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "horas", PriorityService.INSERT_SIGNATURE);
                }
                case "UPDATE_PRIORIDAD" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "nombre", "codigo", "peso", "horas", "activo"),
                            PriorityService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "nombre",
                            PriorityService.MAX_NAME_LENGTH,
                            PriorityService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "codigo",
                            PriorityService.MAX_CODE_LENGTH,
                            PriorityService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveInt(command, "peso", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.requirePositiveInt(command, "horas", PriorityService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "activo", PriorityService.UPDATE_SIGNATURE);
                }
                case "LIST_TICKET" ->
                        CommandInputValidator.rejectUnknownKeys(command, Set.of(), TicketService.LIST_SIGNATURE);
                case "SHOW_TICKET" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "page", "limit"),
                            TicketService.SHOW_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", TicketService.SHOW_SIGNATURE);
                    CommandInputValidator.optionalPositiveInt(
                            command,
                            "page",
                            TicketService.DEFAULT_MESSAGES_PAGE,
                            Integer.MAX_VALUE,
                            TicketService.SHOW_SIGNATURE
                    );
                    CommandInputValidator.optionalPositiveInt(
                            command,
                            "limit",
                            TicketService.DEFAULT_MESSAGES_LIMIT,
                            TicketService.MAX_MESSAGES_LIMIT,
                            TicketService.SHOW_SIGNATURE
                    );
                }
                case "INSERT_TICKET" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            TicketService.INSERT_ALLOWED_KEYS,
                            TicketService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "asunto",
                            TicketService.MAX_SUBJECT_LENGTH,
                            TicketService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command,
                            "descripcion",
                            TicketService.MAX_DESCRIPTION_LENGTH,
                            TicketService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLongListAlias(
                            command,
                            "categoria",
                            "categorias",
                            TicketService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "prioridad", TicketService.INSERT_SIGNATURE);
                    CommandInputValidator.optionalPositiveLong(command, "conversacion", TicketService.INSERT_SIGNATURE);
                }
                case "TICKET_RESPONSE" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            TicketService.RESPONSE_ALLOWED_KEYS,
                            TicketService.RESPONSE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", TicketService.RESPONSE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "response",
                            TicketService.MAX_RESPONSE_LENGTH,
                            TicketService.RESPONSE_SIGNATURE
                    );
                }
                case "RESOLVER_TICKET" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), TicketService.RESOLVE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", TicketService.RESOLVE_SIGNATURE);
                }
                case "CERRAR_TICKET" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), TicketService.CLOSE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", TicketService.CLOSE_SIGNATURE);
                }
                case "SOLICITAR_REASIGNACION" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, AssignmentService.REQUEST_ALLOWED_KEYS, AssignmentService.REQUEST_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "ticket", AssignmentService.REQUEST_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "tecnico", AssignmentService.REQUEST_SIGNATURE);
                    CommandInputValidator.requireString(
                            command, "motivo", AssignmentService.MAX_REASON_LENGTH, AssignmentService.REQUEST_SIGNATURE);
                }
                case "ASIGNAR_TICKET" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, AssignmentService.ASSIGN_ALLOWED_KEYS, AssignmentService.ASSIGN_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "ticket", AssignmentService.ASSIGN_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "tecnico", AssignmentService.ASSIGN_SIGNATURE);
                    String reason = CommandInputValidator.optionalString(
                            command, "motivo", AssignmentService.ASSIGN_SIGNATURE);
                    if (reason != null && reason.length() > AssignmentService.MAX_REASON_LENGTH) {
                        throw new IllegalArgumentException(
                                "Parameter 'motivo' exceeds maximum length of "
                                        + AssignmentService.MAX_REASON_LENGTH + " characters.");
                    }
                }
                case "RESOLVER_REASIGNACION" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, AssignmentService.RESOLVE_ALLOWED_KEYS, AssignmentService.RESOLVE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", AssignmentService.RESOLVE_SIGNATURE);
                    CommandInputValidator.requireBoolean(command, "aprobada", AssignmentService.RESOLVE_SIGNATURE);
                    String reason = CommandInputValidator.optionalString(
                            command, "motivo", AssignmentService.RESOLVE_SIGNATURE);
                    if (reason != null && reason.length() > AssignmentService.MAX_REASON_LENGTH) {
                        throw new IllegalArgumentException(
                                "Parameter 'motivo' exceeds maximum length of "
                                        + AssignmentService.MAX_REASON_LENGTH + " characters.");
                    }
                }
                case "LIST_ASIGNACION" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, AssignmentService.LIST_ALLOWED_KEYS, AssignmentService.LIST_SIGNATURE);
                    CommandInputValidator.optionalString(command, "estado", AssignmentService.LIST_SIGNATURE);
                    CommandInputValidator.optionalPositiveLong(command, "ticket", AssignmentService.LIST_SIGNATURE);
                }
                case "LIST_NOTIFICACION" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, NotificationService.LIST_ALLOWED_KEYS, NotificationService.LIST_SIGNATURE);
                    CommandInputValidator.optionalPositiveInt(
                            command,
                            "page",
                            NotificationService.DEFAULT_PAGE,
                            Integer.MAX_VALUE,
                            NotificationService.LIST_SIGNATURE);
                    CommandInputValidator.optionalPositiveInt(
                            command,
                            "limit",
                            NotificationService.DEFAULT_LIMIT,
                            NotificationService.MAX_LIMIT,
                            NotificationService.LIST_SIGNATURE);
                }
                case "BOT_PREGUNTAR" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("nueva", "texto"),
                            BotService.ASK_SIGNATURE
                    );
                    CommandInputValidator.requireBoolean(command, "nueva", BotService.ASK_SIGNATURE);
                    CommandInputValidator.requireString(
                            command,
                            "texto",
                            BotService.MAX_TEXT_LENGTH,
                            BotService.ASK_SIGNATURE
                    );
                }
                case "BOT_RESUELTO" ->
                        CommandInputValidator.rejectUnknownKeys(command, Set.of(), BotService.RESOLVED_SIGNATURE);
                case "LIST_FAQ" -> CommandInputValidator.parseActiveFilter(command, FaqService.LIST_SIGNATURE);
                case "SHOW_FAQ" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), FaqService.SHOW_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", FaqService.SHOW_SIGNATURE);
                }
                case "DELETE_FAQ" -> {
                    CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), FaqService.DELETE_SIGNATURE);
                    CommandInputValidator.requirePositiveLong(command, "id", FaqService.DELETE_SIGNATURE);
                }
                case "INSERT_FAQ" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("pregunta", "respuesta"),
                            FaqService.INSERT_SIGNATURE
                    );
                    CommandInputValidator.requireString(
                            command, "pregunta", FaqService.MAX_QUESTION_LENGTH, FaqService.INSERT_SIGNATURE);
                    CommandInputValidator.requireString(
                            command, "respuesta", FaqService.MAX_ANSWER_LENGTH, FaqService.INSERT_SIGNATURE);
                }
                case "UPDATE_FAQ" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command,
                            Set.of("id", "pregunta", "respuesta", "activo"),
                            FaqService.UPDATE_SIGNATURE
                    );
                    CommandInputValidator.requirePositiveLong(command, "id", FaqService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command, "pregunta", FaqService.MAX_QUESTION_LENGTH, FaqService.UPDATE_SIGNATURE);
                    CommandInputValidator.requireString(
                            command, "respuesta", FaqService.MAX_ANSWER_LENGTH, FaqService.UPDATE_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "activo", FaqService.UPDATE_SIGNATURE);
                }
                case "LIST_CONVERSACION" -> {
                    CommandInputValidator.rejectUnknownKeys(
                            command, Set.of("resuelto", "ticket"), ConversationService.LIST_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "resuelto", ConversationService.LIST_SIGNATURE);
                    CommandInputValidator.optionalBoolean(command, "ticket", ConversationService.LIST_SIGNATURE);
                }
                case "AUDITAR_BOT" ->
                        CommandInputValidator.rejectUnknownKeys(command, Set.of(), ConversationService.AUDIT_SIGNATURE);
                case "METRICAS_FRT" -> MetricsService.validate(command, MetricsService.FRT_SIGNATURE);
                case "METRICAS_MTTR" -> MetricsService.validate(command, MetricsService.MTTR_SIGNATURE);
                case "REPORTE_TICKETS" -> ReportService.validateTicketsReport(command);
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
