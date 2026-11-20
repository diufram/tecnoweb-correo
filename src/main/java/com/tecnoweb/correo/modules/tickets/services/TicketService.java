package com.tecnoweb.correo.modules.tickets.services;

import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.notifications.services.NotificationService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.tickets.dto.CreateTicketDTO;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.tickets.services.TicketAttachmentStorageService.StoredAttachmentResult;
import com.tecnoweb.correo.modules.tickets.state.TicketStateContext;
import com.tecnoweb.correo.modules.tickets.validation.TicketValidator;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.TicketAttachment;
import com.tecnoweb.correo.shared.infra.db.models.TicketMessage;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.EmailReplyCleaner;
import com.tecnoweb.correo.shared.infra.email.IncomingAttachment;
import com.tecnoweb.correo.shared.infra.email.IncomingMailMessage;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class TicketService {

    public static final String DEFAULT_STATUS = "EN_ESPERA";
    public static final String CHANNEL_EMAIL = "EMAIL";
    public static final String SENDER_TYPE_SUPPORT = "SOPORTE";
    public static final String SENDER_TYPE_CLIENT = "CLIENTE";
    public static final int MAX_SUBJECT_LENGTH = TicketValidator.MAX_SUBJECT_LENGTH;
    public static final String LIST_SIGNATURE = "LIST_TICKET[]";
    public static final String SHOW_SIGNATURE = "SHOW_TICKET[id: int, page?: int, limit?: int]";
    public static final int MAX_DESCRIPTION_LENGTH = 1000;
    public static final int MAX_RESPONSE_LENGTH = 2000;
    public static final Set<String> INSERT_ALLOWED_KEYS = Set.of(
            "asunto", "descripcion", "categoria", "categorias", "prioridad", "conversacion");
    public static final String INSERT_SIGNATURE =
            "INSERT_TICKET[asunto: string, descripcion: string, categoria: int[], prioridad: int, conversacion?: int]";
    public static final Set<String> RESPONSE_ALLOWED_KEYS = Set.of("id", "response");
    public static final String RESPONSE_SIGNATURE = "TICKET_RESPONSE[id: int, response: string]";
    public static final String RESOLVE_SIGNATURE = "RESOLVER_TICKET[id: int]";
    public static final String CLOSE_SIGNATURE = "CERRAR_TICKET[id: int]";
    public static final int DEFAULT_MESSAGES_PAGE = 1;
    public static final int DEFAULT_MESSAGES_LIMIT = 10;
    public static final int MAX_MESSAGES_LIMIT = 50;
    public static final Set<String> ALLOWED_REQUESTER_ROLES = Set.of("DOCENTE", "ESTUDIANTE", "VISITANTE");
    private static final Set<String> SUPPORT_ROLES = Set.of("DIRECTOR", "TECNICO");
    private static final String ASSIGNED_DIRECTOR_ROLE = "DIRECTOR";
    private static final String ASSIGNED_TECHNICIAN_ROLE = "TECNICO";
    private static final Pattern TICKET_CODE_PATTERN = Pattern.compile("\\b(TCK-\\d+)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern EXPLICIT_COMMAND_PATTERN = Pattern.compile("^\\s*[A-Z][A-Z0-9_]*\\s*\\[", Pattern.CASE_INSENSITIVE);
    private static final int MAX_SENDER_TEXT_LENGTH = 150;
    private static final int MAX_EMAIL_MESSAGE_ID_LENGTH = 255;

    private static final String[] HEADERS = {
            "Codigo",
            "Solicitante",
            "Tecnico",
            "Prioridad",
            "Categorias",
            "Asunto",
            "Estado",
            "Fecha Creacion",
            "Fecha Respuesta",
            "Fecha Cierre",
            "Fecha Resuelto"
    };

    private static final String[] REPLY_HEADERS = {
            "Ticket",
            "Estado",
            "Tipo Emisor",
            "Remitente",
            "Adjuntos Guardados",
            "Fecha"
    };

    private static final String[] MESSAGE_HEADERS = {
            "#",
            "Fecha",
            "Emisor",
            "Tipo",
            "Canal",
            "Mensaje",
            "Adjuntos"
    };

    private final TicketRepository ticketRepository;
    private final SMTPService smtpService;
    private final TicketAttachmentStorageService attachmentStorageService;
    private final UserService userService;
    private final PriorityService priorityService;
    private final CategoryService categoryService;
    private final ConversationService conversationService;
    private final NotificationService notificationService;

    public TicketService() {
        this(
                new TicketRepository(),
                new SMTPService(),
                new TicketAttachmentStorageService(),
                new UserService(),
                new PriorityService(),
                new CategoryService(),
                new ConversationService(),
                new NotificationService());
    }

    public TicketService(
            TicketRepository ticketRepository,
            SMTPService smtpService,
            UserService userService,
            PriorityService priorityService,
            CategoryService categoryService) {
        this(
                ticketRepository,
                smtpService,
                new TicketAttachmentStorageService(),
                userService,
                priorityService,
                categoryService,
                new ConversationService(),
                null);
    }

    public TicketService(
            TicketRepository ticketRepository,
            SMTPService smtpService,
            TicketAttachmentStorageService attachmentStorageService,
            UserService userService,
            PriorityService priorityService,
            CategoryService categoryService,
            ConversationService conversationService,
            NotificationService notificationService) {
        this.ticketRepository = ticketRepository;
        this.smtpService = smtpService;
        this.attachmentStorageService = attachmentStorageService;
        this.userService = userService;
        this.priorityService = priorityService;
        this.categoryService = categoryService;
        this.conversationService = conversationService;
        this.notificationService = notificationService;
    }

    public Optional<Ticket> findByIdWithDetails(Long id) {
        return ticketRepository.findByIdWithDetails(id);
    }

    public Ticket assignTechnician(Long ticketId, User technician) {
        return ticketRepository.updateAssignedTechnician(ticketId, technician);
    }

    public Ticket create(CreateTicketDTO dto) {
        TicketValidator.validateCreate(dto);

        User requester = resolveActiveRequester(dto.getSolicitanteId());
        Priority priority = resolveActivePriority(dto.getPrioridadId());
        Set<Category> categories = resolveActiveCategories(dto.getCategoriaIds());
        List<User> supportParticipants = resolveSupportParticipants(priority.getId(), categories);
        User assignedTechnician = supportParticipants.get(0);
        Conversation conversation = resolveOptionalConversation(dto.getConversacionId(), requester.getId());

        int correlative = ticketRepository.findNextCorrelative();
        String code = String.format("TCK-%05d", correlative);

        Ticket ticket = new Ticket();
        ticket.setCode(code);
        ticket.setRequester(requester);
        ticket.setAssignedTechnician(assignedTechnician);
        ticket.setPriority(priority);
        ticket.setCategories(categories);
        ticket.setSubject(dto.getAsunto().trim());
        ticket.setDescription(dto.getDescripcion().trim());
        ticket.setStatus(DEFAULT_STATUS);
        ticket.setRespondedAt(null);
        ticket.setResolvedAt(null);
        ticket.setClosedAt(null);
        if (conversation != null) {
            ticket.setConversation(conversation);
        }

        Ticket created = ticketRepository.create(ticket);
        if (notificationService != null) {
            notificationService.notifyTicketAssigned(created, assignedTechnician, requester);
        }

        List<String> observerEmails = extractObserverEmails(supportParticipants, requester.getEmail());
        String messageId = smtpService.sendTicketThreadOpened(
                requester.getEmail(),
                observerEmails,
                created.getCode(),
                created.getSubject());
        if (messageId != null && !messageId.isBlank()) {
            created.setEmailThread(messageId);
            ticketRepository.updateEmailThread(created.getId(), messageId);
        }

        return created;
    }

    public ResponseDTO createFromCommand(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, INSERT_ALLOWED_KEYS, INSERT_SIGNATURE);
            String subject = CommandInputValidator.requireString(
                    command, "asunto", MAX_SUBJECT_LENGTH, INSERT_SIGNATURE);
            String description = CommandInputValidator.requireString(
                    command, "descripcion", MAX_DESCRIPTION_LENGTH, INSERT_SIGNATURE);
            List<Long> categoryIds = CommandInputValidator.requirePositiveLongListAlias(
                    command, "categoria", "categorias", INSERT_SIGNATURE);
            long priorityId = CommandInputValidator.requirePositiveLong(command, "prioridad", INSERT_SIGNATURE);
            Long explicitConversationId = CommandInputValidator.optionalPositiveLong(
                    command, "conversacion", INSERT_SIGNATURE);

            User requester = userService.findActiveByEmail(command.getSender())
                    .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + command.getSender()));
            Long conversationId = explicitConversationId != null
                    ? explicitConversationId
                    : (conversationService == null
                            ? null
                            : conversationService.findLatestWithoutTicketByUserId(requester.getId())
                                    .map(Conversation::getId)
                                    .orElse(null));

            CreateTicketDTO dto = new CreateTicketDTO(
                    requester.getId(), null, priorityId, categoryIds, subject, description);
            dto.setConversacionId(conversationId);
            Ticket created = create(dto);

            Ticket detailed = ticketRepository.findByIdWithDetails(created.getId()).orElse(created);
            return new ResponseDTO("Ticket Created", toTable(List.of(detailed)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO respondFromCommand(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, RESPONSE_ALLOWED_KEYS, RESPONSE_SIGNATURE);
            long ticketId = CommandInputValidator.requirePositiveLong(command, "id", RESPONSE_SIGNATURE);
            String responseBody = CommandInputValidator.requireString(
                    command, "response", MAX_RESPONSE_LENGTH, RESPONSE_SIGNATURE);

            User supportUser = userService.findActiveByEmail(command.getSender())
                    .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + command.getSender()));
            String senderRole = supportUser.getRole() != null && supportUser.getRole().getName() != null
                    ? supportUser.getRole().getName().trim().toUpperCase(Locale.ROOT)
                    : "";
            if (!SUPPORT_ROLES.contains(senderRole) || !Boolean.TRUE.equals(supportUser.getRole().getInternal())) {
                return CommandInputValidator.errorResponse(
                        "Only active DIRECTOR or TECNICO users can execute TICKET_RESPONSE.");
            }

            Optional<Ticket> ticketOpt = ticketRepository.findByIdWithDetails(ticketId);
            if (ticketOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("Ticket not found with id: " + ticketId);
            }

            Ticket ticket = ticketOpt.get();
            if (!ASSIGNED_DIRECTOR_ROLE.equals(senderRole)) {
                Long assignedId = ticket.getAssignedTechnician() == null ? null : ticket.getAssignedTechnician().getId();
                if (assignedId == null || !assignedId.equals(supportUser.getId())) {
                    return CommandInputValidator.errorResponse(
                            "Only a DIRECTOR or the assigned TECNICO can respond to ticket " + ticket.getCode() + ".");
                }
            }

            LocalDateTime now = LocalDateTime.now();
            try {
                TicketStateContext stateContext = TicketStateContext.fromTicket(ticket);
                stateContext.onSupportReply(now);
            } catch (IllegalStateException ex) {
                return CommandInputValidator.errorResponse("Ticket " + ticket.getCode() + ": " + ex.getMessage());
            }

            String supportName = resolveSenderName(null, supportUser);
            List<String> observerEmails = resolveReplyObserverEmails(ticket, supportUser.getEmail());
            String sentMessageId = null;
            if (ticket.getRequester() != null && ticket.getRequester().getEmail() != null
                    && !ticket.getRequester().getEmail().isBlank()) {
                sentMessageId = smtpService.sendTicketSupportReply(
                        ticket.getRequester().getEmail(),
                        observerEmails,
                        ticket.getCode(),
                        ticket.getSubject(),
                        ticket.getEmailThread(),
                        supportName,
                        responseBody);
            }

            TicketMessage reply = new TicketMessage();
            reply.setTicket(ticket);
            reply.setUser(supportUser);
            reply.setSenderType(SENDER_TYPE_SUPPORT);
            reply.setSourceChannel(CHANNEL_EMAIL);
            reply.setSenderEmail(truncate(supportUser.getEmail(), MAX_SENDER_TEXT_LENGTH));
            reply.setSenderName(supportName);
            reply.setMessageBody(responseBody);
            reply.setEmailMessageId(normalizeMessageId(sentMessageId));
            reply.setAttachments(new ArrayList<>());

            TicketMessage saved = ticketRepository.saveReply(ticket, reply);
            if (notificationService != null) {
                notificationService.notifySupportReply(ticket, supportName);
            }
            String senderLabel = saved.getSenderName() != null && !saved.getSenderName().isBlank()
                    ? saved.getSenderName() + " <" + saved.getSenderEmail() + ">"
                    : saved.getSenderEmail();

            String[][] rows = new String[][] {
                    REPLY_HEADERS,
                    new String[] {
                            CommandInputValidator.nullSafe(ticket.getCode()),
                            CommandInputValidator.nullSafe(ticket.getStatus()),
                            SENDER_TYPE_SUPPORT,
                            senderLabel,
                            "0",
                            CommandInputValidator.formatTimestamp(saved.getCreatedAt() == null ? now : saved.getCreatedAt())
                    }
            };
            return new ResponseDTO("Respuesta registrada en Ticket " + ticket.getCode(), rows, null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO resolveFromCommand(CommandDTO command) {
        return transitionStateFromCommand(command, RESOLVE_SIGNATURE, true);
    }

    public ResponseDTO closeFromCommand(CommandDTO command) {
        return transitionStateFromCommand(command, CLOSE_SIGNATURE, false);
    }

    private ResponseDTO transitionStateFromCommand(CommandDTO command, String signature, boolean isResolve) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), signature);
            long ticketId = CommandInputValidator.requirePositiveLong(command, "id", signature);

            User actor = userService.findActiveByEmail(command.getSender())
                    .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + command.getSender()));
            if (actor.getRole() == null || !Boolean.TRUE.equals(actor.getRole().getInternal())) {
                return CommandInputValidator.errorResponse(
                        "Only active internal users (rol.es_interno=true) can execute "
                                + (isResolve ? "RESOLVER_TICKET" : "CERRAR_TICKET") + ".");
            }

            Optional<Ticket> ticketOpt = ticketRepository.findByIdWithDetails(ticketId);
            if (ticketOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("Ticket not found with id: " + ticketId);
            }

            Ticket ticket = ticketOpt.get();
            String previousStatus = ticket.getStatus();
            LocalDateTime now = LocalDateTime.now();
            try {
                TicketStateContext stateContext = TicketStateContext.fromTicket(ticket);
                if (isResolve) {
                    stateContext.resolve(now);
                } else {
                    stateContext.close(now);
                }
            } catch (IllegalStateException ex) {
                return CommandInputValidator.errorResponse("Ticket " + ticket.getCode() + ": " + ex.getMessage());
            }

            ticketRepository.updateLifecycleState(ticket);

            boolean statusChanged = previousStatus == null || !previousStatus.equalsIgnoreCase(ticket.getStatus());
            String actorName = resolveSenderName(null, actor);
            if (statusChanged && notificationService != null) {
                notificationService.notifyTicketStatusChanged(ticket, previousStatus, actor, actorName);
            }
            if (statusChanged
                    && ticket.getRequester() != null
                    && ticket.getRequester().getEmail() != null
                    && !ticket.getRequester().getEmail().isBlank()) {
                smtpService.sendTicketStatusChanged(
                        ticket.getRequester().getEmail(),
                        ticket.getCode(),
                        ticket.getSubject(),
                        ticket.getEmailThread(),
                        ticket.getStatus(),
                        actorName);
            }

            Ticket detailed = ticketRepository.findByIdWithDetails(ticket.getId()).orElse(ticket);
            String title = isResolve ? "Ticket Resuelto" : "Ticket Cerrado";
            return new ResponseDTO(title, toTable(List.of(detailed)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private List<String> resolveReplyObserverEmails(Ticket ticket, String senderEmail) {
        if (ticket.getPriority() == null || ticket.getCategories() == null || ticket.getCategories().isEmpty()) {
            return List.of();
        }
        String requesterEmail = ticket.getRequester() == null ? "" : CommandInputValidator.nullSafe(ticket.getRequester().getEmail());
        String requesterNormalized = requesterEmail.trim().toLowerCase(Locale.ROOT);
        String senderNormalized = senderEmail == null ? "" : senderEmail.trim().toLowerCase(Locale.ROOT);

        Set<Long> requiredCategoryIds = ticket.getCategories().stream()
                .map(Category::getId)
                .collect(Collectors.toSet());
        List<User> candidates = userService.findActiveSupportUsersWithCompetencies();
        Set<String> seen = new LinkedHashSet<>();
        List<String> ccEmails = new ArrayList<>();
        for (User candidate : candidates) {
            if (!Boolean.TRUE.equals(candidate.getActive()) || candidate.getEmail() == null
                    || candidate.getEmail().isBlank()) {
                continue;
            }
            if (!matchesTicketCompetencies(candidate, ticket.getPriority().getId(), requiredCategoryIds)) {
                continue;
            }
            String trimmed = candidate.getEmail().trim();
            String normalized = trimmed.toLowerCase(Locale.ROOT);
            if (!normalized.equals(requesterNormalized) && !normalized.equals(senderNormalized) && seen.add(normalized)) {
                ccEmails.add(trimmed);
            }
        }
        return ccEmails;
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of(), LIST_SIGNATURE);
            List<Ticket> tickets = ticketRepository.findAllWithDetails();
            if (tickets.isEmpty()) {
                return new ResponseDTO("Tickets", new String[0][0], null);
            }
            return new ResponseDTO("Tickets", toTable(tickets), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO show(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id", "page", "limit"), SHOW_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", SHOW_SIGNATURE);
            int page = CommandInputValidator.optionalPositiveInt(
                    command, "page", DEFAULT_MESSAGES_PAGE, Integer.MAX_VALUE, SHOW_SIGNATURE);
            int limit = CommandInputValidator.optionalPositiveInt(
                    command, "limit", DEFAULT_MESSAGES_LIMIT, MAX_MESSAGES_LIMIT, SHOW_SIGNATURE);

            Optional<Ticket> ticketOpt = ticketRepository.findByIdWithDetails(id);
            if (ticketOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("Ticket not found with id: " + id);
            }

            Ticket ticket = ticketOpt.get();
            long totalMessages = ticketRepository.countMessagesByTicketId(id);
            int totalPages = totalMessages == 0 ? 1 : (int) Math.ceil((double) totalMessages / limit);
            List<TicketMessage> pageMessages = ticketRepository.findMessagesPageByTicketId(id, page, limit);

            ResponseDTO response = new ResponseDTO(
                    "Ticket " + CommandInputValidator.nullSafe(ticket.getCode()),
                    toMessageTable(pageMessages, page, limit),
                    null);
            response.setSummaryFields(buildTicketSummary(ticket));
            response.setSectionSubtitle(
                    buildPaginationSubtitle(id, page, limit, totalPages, totalMessages, pageMessages.size()));
            return response;
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public Optional<ResponseDTO> handleIncomingReply(IncomingMailMessage mail) {
        if (mail == null) {
            return Optional.empty();
        }
        Optional<Ticket> ticketOpt = findMatchingTicket(mail);
        if (ticketOpt.isEmpty()) {
            return Optional.empty();
        }

        Ticket ticket = ticketOpt.get();
        String incomingMessageId = normalizeMessageId(mail.messageId());
        if (incomingMessageId != null && ticketRepository.existsMessageByEmailMessageId(incomingMessageId)) {
            return Optional.of(CommandInputValidator.errorResponse(
                    "Duplicate email reply ignored for ticket " + ticket.getCode() + "."));
        }

        Optional<User> registeredUser = userService.findActiveByEmail(mail.senderEmail());
        String senderType = resolveSenderType(registeredUser.orElse(null));

        LocalDateTime now = LocalDateTime.now();
        try {
            TicketStateContext stateContext = TicketStateContext.fromTicket(ticket);
            if (SENDER_TYPE_SUPPORT.equals(senderType)) {
                stateContext.onSupportReply(now);
            } else {
                stateContext.onClientReply();
            }
        } catch (IllegalStateException ex) {
            return Optional.of(CommandInputValidator.errorResponse(
                    "Ticket " + ticket.getCode() + ": " + ex.getMessage()));
        }

        TicketMessage reply = buildReplyMessage(ticket, mail, registeredUser.orElse(null), senderType,
                incomingMessageId);
        List<TicketAttachment> attachments = storeAttachments(reply, mail.attachments());
        reply.setAttachments(attachments);

        TicketMessage saved = ticketRepository.saveReply(ticket, reply);
        if (notificationService != null) {
            if (SENDER_TYPE_SUPPORT.equals(senderType)) {
                notificationService.notifySupportReply(
                        ticket,
                        saved.getSenderName() != null ? saved.getSenderName() : saved.getSenderEmail());
            } else {
                notificationService.notifyClientReply(
                        ticket,
                        saved.getSenderName() != null ? saved.getSenderName() : saved.getSenderEmail());
            }
        }
        String senderLabel = saved.getSenderName() != null && !saved.getSenderName().isBlank()
                ? saved.getSenderName() + " <" + saved.getSenderEmail() + ">"
                : saved.getSenderEmail();

        String[][] rows = new String[][] {
                REPLY_HEADERS,
                new String[] {
                        CommandInputValidator.nullSafe(ticket.getCode()),
                        CommandInputValidator.nullSafe(ticket.getStatus()),
                        senderType,
                        senderLabel,
                        String.valueOf(attachments.size()),
                        CommandInputValidator.formatTimestamp(saved.getCreatedAt() == null ? now : saved.getCreatedAt())
                }
        };
        return Optional.of(new ResponseDTO("Respuesta registrada en Ticket " + ticket.getCode(), rows, null));
    }

    private Optional<Ticket> findMatchingTicket(IncomingMailMessage mail) {
        String subject = mail.subject();
        if (subject != null && EXPLICIT_COMMAND_PATTERN.matcher(subject).find()) {
            return Optional.empty();
        }
        if (!mail.replyReferenceIds().isEmpty()) {
            Optional<Ticket> byThread = ticketRepository.findByThreadOrMessageIds(mail.replyReferenceIds());
            if (byThread.isPresent()) {
                return byThread;
            }
        }
        if (subject != null && !subject.isBlank()) {
            Matcher matcher = TICKET_CODE_PATTERN.matcher(subject);
            if (matcher.find()) {
                return ticketRepository.findByCode(matcher.group(1).toUpperCase(Locale.ROOT));
            }
        }
        return Optional.empty();
    }

    private String resolveSenderType(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return SENDER_TYPE_CLIENT;
        }
        String roleName = user.getRole().getName().trim().toUpperCase(Locale.ROOT);
        return SUPPORT_ROLES.contains(roleName) ? SENDER_TYPE_SUPPORT : SENDER_TYPE_CLIENT;
    }

    private TicketMessage buildReplyMessage(
            Ticket ticket,
            IncomingMailMessage mail,
            User registeredUser,
            String senderType,
            String incomingMessageId) {
        TicketMessage message = new TicketMessage();
        message.setTicket(ticket);
        message.setUser(registeredUser);
        message.setSenderType(senderType);
        message.setSourceChannel(CHANNEL_EMAIL);
        message.setSenderEmail(truncate(mail.senderEmail(), MAX_SENDER_TEXT_LENGTH));
        message.setSenderName(resolveSenderName(mail.senderName(), registeredUser));
        message.setMessageBody(resolveBodyText(mail));
        message.setEmailMessageId(incomingMessageId);
        return message;
    }

    private List<TicketAttachment> storeAttachments(TicketMessage message, List<IncomingAttachment> incoming) {
        if (incoming == null || incoming.isEmpty()) {
            return new ArrayList<>();
        }
        List<TicketAttachment> storedList = new ArrayList<>(incoming.size());
        for (IncomingAttachment item : incoming) {
            StoredAttachmentResult result = attachmentStorageService.store(item);
            TicketAttachment attachment = new TicketAttachment();
            attachment.setMessage(message);
            attachment.setOriginalName(result.originalName());
            attachment.setExtension(result.extension());
            attachment.setStoredName(result.storedName());
            attachment.setStoredPath(result.storedPath());
            storedList.add(attachment);
        }
        return storedList;
    }

    private String resolveSenderName(String mailSenderName, User registeredUser) {
        if (mailSenderName != null && !mailSenderName.isBlank()) {
            return truncate(mailSenderName.trim(), MAX_SENDER_TEXT_LENGTH);
        }
        if (registeredUser != null) {
            String fullName = formatUserName(registeredUser, "");
            if (!fullName.isBlank()) {
                return truncate(fullName, MAX_SENDER_TEXT_LENGTH);
            }
        }
        return null;
    }

    private String resolveBodyText(IncomingMailMessage mail) {
        if (mail.bodyText() != null && !mail.bodyText().isBlank()) {
            String cleaned = EmailReplyCleaner.extractCleanReplyText(mail.bodyText());
            if (!cleaned.isBlank()) {
                return cleaned;
            }
        }
        if (!mail.attachments().isEmpty()) {
            return "[Adjunto enviado por correo]";
        }
        return "[Mensaje vacio enviado por correo]";
    }

    private String normalizeMessageId(String rawMessageId) {
        if (rawMessageId == null || rawMessageId.isBlank()) {
            return null;
        }
        return truncate(rawMessageId.trim(), MAX_EMAIL_MESSAGE_ID_LENGTH);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private User resolveActiveRequester(Long userId) {
        User user = userService.findById(userId)
                .orElseThrow(
                        () -> new IllegalArgumentException("User not found for solicitante with id: " + userId));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("User for solicitante is inactive with id: " + userId);
        }
        if (user.getRole() == null) {
            throw new IllegalArgumentException("User for solicitante has no role assigned with id: " + userId);
        }
        if (!Boolean.FALSE.equals(user.getRole().getInternal())) {
            String roleName = user.getRole().getName() != null
                    ? user.getRole().getName().trim().toUpperCase(Locale.ROOT)
                    : "";
            throw new IllegalArgumentException(
                    "Solicitante role '" + roleName
                            + "' is internal (es_interno=true) and cannot open a ticket. Allowed roles must have es_interno=false.");
        }
        return user;
    }

    private Conversation resolveOptionalConversation(Long conversationId, Long requesterId) {
        if (conversationId == null || conversationService == null) {
            return null;
        }
        Conversation conversation = conversationService.findByIdWithUserAndTicket(conversationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Conversation not found with id: " + conversationId));
        if (conversation.getTicket() != null) {
            throw new IllegalArgumentException(
                    "Conversation " + conversationId + " is already linked to a ticket.");
        }
        if (conversation.getUser() != null && conversation.getUser().getId() != null
                && !conversation.getUser().getId().equals(requesterId)) {
            throw new IllegalArgumentException(
                    "Conversation " + conversationId + " does not belong to requester with id: " + requesterId);
        }
        return conversation;
    }

    private List<User> resolveSupportParticipants(Long priorityId, Set<Category> categories) {
        Set<Long> requiredCategoryIds = categories.stream()
                .map(Category::getId)
                .collect(Collectors.toSet());

        List<User> candidates = userService.findActiveSupportUsersWithCompetencies();
        List<User> matchingDirectors = new ArrayList<>();
        List<User> matchingTechnicians = new ArrayList<>();

        for (User candidate : candidates) {
            if (!Boolean.TRUE.equals(candidate.getActive())
                    || candidate.getRole() == null
                    || candidate.getRole().getName() == null) {
                continue;
            }
            String roleName = candidate.getRole().getName().trim().toUpperCase(Locale.ROOT);
            boolean isDirector = ASSIGNED_DIRECTOR_ROLE.equals(roleName);
            boolean isTechnician = ASSIGNED_TECHNICIAN_ROLE.equals(roleName);
            if (!isDirector && !isTechnician) {
                continue;
            }
            if (!matchesTicketCompetencies(candidate, priorityId, requiredCategoryIds)) {
                continue;
            }
            if (isDirector) {
                matchingDirectors.add(candidate);
            } else {
                matchingTechnicians.add(candidate);
            }
        }

        List<User> ordered = new ArrayList<>(matchingDirectors.size() + matchingTechnicians.size());
        ordered.addAll(matchingDirectors);
        ordered.addAll(matchingTechnicians);

        if (ordered.isEmpty()) {
            throw new IllegalArgumentException(
                    "No active DIRECTOR or TECNICO found assigned to priority id " + priorityId
                            + " and categories " + requiredCategoryIds);
        }
        return ordered;
    }

    private boolean matchesTicketCompetencies(User user, Long priorityId, Set<Long> requiredCategoryIds) {
        boolean hasPriority = user.getPriorities() != null
                && user.getPriorities().stream().anyMatch(p -> priorityId.equals(p.getId()));
        if (!hasPriority) {
            return false;
        }
        Set<Long> userCategoryIds = user.getCategories() == null
                ? Set.of()
                : user.getCategories().stream().map(Category::getId).collect(Collectors.toSet());
        return userCategoryIds.containsAll(requiredCategoryIds);
    }

    private List<String> extractObserverEmails(List<User> supportParticipants, String requesterEmail) {
        String requesterNormalized = requesterEmail == null ? "" : requesterEmail.trim().toLowerCase(Locale.ROOT);
        Set<String> seen = new LinkedHashSet<>();
        List<String> emails = new ArrayList<>();
        for (User participant : supportParticipants) {
            if (participant == null || participant.getEmail() == null || participant.getEmail().isBlank()) {
                continue;
            }
            String trimmed = participant.getEmail().trim();
            String normalized = trimmed.toLowerCase(Locale.ROOT);
            if (!normalized.equals(requesterNormalized) && seen.add(normalized)) {
                emails.add(trimmed);
            }
        }
        return emails;
    }

    private Priority resolveActivePriority(Long priorityId) {
        Priority priority = priorityService.findById(priorityId)
                .orElseThrow(() -> new IllegalArgumentException("Priority not found with id: " + priorityId));
        if (!Boolean.TRUE.equals(priority.getActive())) {
            throw new IllegalArgumentException("Priority is inactive with id: " + priorityId);
        }
        return priority;
    }

    private Set<Category> resolveActiveCategories(List<Long> rawIds) {
        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(rawIds));
        List<Category> found = categoryService.findByIds(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            Set<Long> foundIds = found.stream().map(Category::getId).collect(Collectors.toSet());
            List<Long> missing = uniqueIds.stream().filter(id -> !foundIds.contains(id)).toList();
            throw new IllegalArgumentException("Category IDs not found: " + missing);
        }
        for (Category category : found) {
            if (!Boolean.TRUE.equals(category.getActive())) {
                throw new IllegalArgumentException("Category is inactive with id: " + category.getId());
            }
        }
        return new LinkedHashSet<>(found);
    }

    private String[][] toTable(List<Ticket> tickets) {
        String[][] rows = new String[tickets.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < tickets.size(); i++) {
            Ticket ticket = tickets.get(i);
            rows[i + 1] = new String[] {
                    CommandInputValidator.nullSafe(ticket.getCode()),
                    formatUserName(ticket.getRequester(), ""),
                    formatUserName(ticket.getAssignedTechnician(), "Sin asignar"),
                    ticket.getPriority() == null ? "" : CommandInputValidator.nullSafe(ticket.getPriority().getName()),
                    formatCategories(ticket.getCategories()),
                    CommandInputValidator.nullSafe(ticket.getSubject()),
                    CommandInputValidator.nullSafe(ticket.getStatus()),
                    CommandInputValidator.formatTimestamp(ticket.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(ticket.getRespondedAt()),
                    CommandInputValidator.formatTimestamp(ticket.getClosedAt()),
                    CommandInputValidator.formatTimestamp(ticket.getResolvedAt())
            };
        }
        return rows;
    }

    private String formatUserName(User user, String fallback) {
        if (user == null) {
            return fallback;
        }
        String firstName = CommandInputValidator.nullSafe(user.getName()).trim();
        String lastName = CommandInputValidator.nullSafe(user.getLastName()).trim();
        String fullName = (firstName + " " + lastName).trim();
        if (!fullName.isEmpty()) {
            return fullName;
        }
        return CommandInputValidator.nullSafe(user.getEmail());
    }

    private String formatCategories(Set<Category> categories) {
        if (categories == null || categories.isEmpty()) {
            return "";
        }
        return categories.stream()
                .map(Category::getName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
    }

    private Map<String, String> buildTicketSummary(Ticket ticket) {
        Map<String, String> summary = new LinkedHashMap<>();
        summary.put("Codigo", CommandInputValidator.nullSafe(ticket.getCode()));
        summary.put("Asunto", CommandInputValidator.nullSafe(ticket.getSubject()));
        summary.put("Estado", formatDisplayStatus(ticket.getStatus()));
        summary.put("Prioridad",
                ticket.getPriority() == null ? "-" : CommandInputValidator.nullSafe(ticket.getPriority().getName()));
        String categoriesText = formatCategories(ticket.getCategories());
        summary.put("Categorias", categoriesText.isBlank() ? "-" : categoriesText);
        summary.put("Solicitante", formatUserOutlook(ticket.getRequester(), "-"));
        summary.put("Tecnico Asignado", formatUserOutlook(ticket.getAssignedTechnician(), "Sin asignar"));
        summary.put("Descripcion", CommandInputValidator.nullSafe(ticket.getDescription()));
        summary.put("Fecha Creacion", formatTimestampOrDash(ticket.getCreatedAt()));
        summary.put("Fecha Respuesta", formatTimestampOrDash(ticket.getRespondedAt()));
        summary.put("Fecha Resuelto", formatTimestampOrDash(ticket.getResolvedAt()));
        summary.put("Fecha Cierre", formatTimestampOrDash(ticket.getClosedAt()));
        return summary;
    }

    private String[][] toMessageTable(List<TicketMessage> messages, int page, int limit) {
        if (messages == null || messages.isEmpty()) {
            return new String[0][0];
        }
        String[][] rows = new String[messages.size() + 1][MESSAGE_HEADERS.length];
        rows[0] = MESSAGE_HEADERS;
        int startIndex = (page - 1) * limit;
        for (int i = 0; i < messages.size(); i++) {
            TicketMessage msg = messages.get(i);
            rows[i + 1] = new String[] {
                    String.valueOf(startIndex + i + 1),
                    formatTimestampOrDash(msg.getCreatedAt()),
                    formatMessageSenderOutlook(msg),
                    CommandInputValidator.nullSafe(msg.getSenderType()),
                    CommandInputValidator.nullSafe(msg.getSourceChannel()),
                    formatCleanMessageBody(msg.getMessageBody()),
                    formatAttachmentOriginalNames(msg.getAttachments())
            };
        }
        return rows;
    }

    private String buildPaginationSubtitle(
            long ticketId,
            int page,
            int limit,
            int totalPages,
            long totalMessages,
            int showingCount) {
        if (totalMessages == 0) {
            return "Mensajes del hilo: este ticket aun no tiene respuestas registradas.";
        }
        String base = "Mensajes del hilo (mas recientes primero): Pagina " + page + " de " + totalPages
                + " (mostrando " + showingCount + " de " + totalMessages + " mensajes).";
        if (page < totalPages) {
            return base + " Siguiente pagina: SHOW_TICKET[id=" + ticketId + ", page=" + (page + 1) + ", limit=" + limit
                    + "]";
        }
        return base;
    }

    private String formatDisplayStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return "-";
        }
        return rawStatus.trim().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private String formatUserOutlook(User user, String fallback) {
        if (user == null) {
            return fallback;
        }
        String fullName = formatUserName(user, "").trim();
        String email = CommandInputValidator.nullSafe(user.getEmail()).trim();
        if (!fullName.isEmpty() && !email.isEmpty() && !fullName.equalsIgnoreCase(email)) {
            return fullName + "<" + email + ">";
        }
        return !email.isEmpty() ? email : fallback;
    }

    private String formatMessageSenderOutlook(TicketMessage msg) {
        String name = msg.getSenderName() == null ? "" : msg.getSenderName().trim();
        if (name.isEmpty() && msg.getUser() != null) {
            name = formatUserName(msg.getUser(), "").trim();
        }
        String email = CommandInputValidator.nullSafe(msg.getSenderEmail()).trim();
        if (!name.isEmpty() && !email.isEmpty() && !name.equalsIgnoreCase(email)) {
            return name + "<" + email + ">";
        }
        return !email.isEmpty() ? email : (name.isEmpty() ? "-" : name);
    }

    private String formatAttachmentOriginalNames(List<TicketAttachment> attachments) {
        if (attachments == null || attachments.isEmpty()) {
            return "-";
        }
        String joined = attachments.stream()
                .map(TicketAttachment::getOriginalName)
                .filter(name -> name != null && !name.isBlank())
                .collect(Collectors.joining(", "));
        return joined.isBlank() ? "-" : joined;
    }

    private String formatTimestampOrDash(LocalDateTime timestamp) {
        String formatted = CommandInputValidator.formatTimestamp(timestamp);
        return formatted.isEmpty() ? "-" : formatted;
    }

    private String formatCleanMessageBody(String rawBody) {
        String safe = CommandInputValidator.nullSafe(rawBody);
        String cleaned = EmailReplyCleaner.extractCleanReplyText(safe);
        return cleaned.isBlank() ? safe.trim() : cleaned;
    }
}
