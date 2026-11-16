package com.tecnoweb.correo.modules.tickets.services;

import com.tecnoweb.correo.modules.tickets.dto.CreateTicketDTO;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.tickets.validation.TicketValidator;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Business service for ticket creation (via Java DTO) and ticket listing (via
 * {@code LIST_TICKET[]}).
 */
public class TicketService {

    public static final String DEFAULT_STATUS = "EN_ESPERA";
    public static final int MAX_SUBJECT_LENGTH = TicketValidator.MAX_SUBJECT_LENGTH;
    public static final String LIST_SIGNATURE = "LIST_TICKET[]";
    public static final Set<String> ALLOWED_REQUESTER_ROLES = Set.of("DOCENTE", "ESTUDIANTE", "VISITANTE");
    private static final String ASSIGNED_DIRECTOR_ROLE = "DIRECTOR";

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

    private final TicketRepository ticketRepository;
    private final SMTPService smtpService;

    public TicketService() {
        this(new TicketRepository(), new SMTPService());
    }

    public TicketService(TicketRepository ticketRepository, SMTPService smtpService) {
        this.ticketRepository = ticketRepository;
        this.smtpService = smtpService;
    }

    /**
     * Creates a new ticket in {@code EN_ESPERA} status, sends the thread-opening
     * email
     * to the requester, and stores the generated {@code Message-ID} in
     * {@code correo_hilo}.
     */
    public Ticket create(CreateTicketDTO dto) {
        TicketValidator.validateCreate(dto);

        User requester = resolveActiveRequester(dto.getSolicitanteId());
        Priority priority = resolveActivePriority(dto.getPrioridadId());
        Set<Category> categories = resolveActiveCategories(dto.getCategoriaIds());
        User technician = resolveDirectorForTicket(priority.getId(), categories);

        int correlative = ticketRepository.findNextCorrelative();
        String code = String.format("TCK-%05d", correlative);

        Ticket ticket = new Ticket();
        ticket.setCode(code);
        ticket.setRequester(requester);
        ticket.setAssignedTechnician(technician);
        ticket.setPriority(priority);
        ticket.setCategories(categories);
        ticket.setSubject(dto.getAsunto().trim());
        ticket.setDescription(dto.getDescripcion().trim());
        ticket.setStatus(DEFAULT_STATUS);
        ticket.setRespondedAt(null);
        ticket.setResolvedAt(null);
        ticket.setClosedAt(null);

        Ticket created = ticketRepository.create(ticket);

        String messageId = smtpService.sendTicketThreadOpened(
                requester.getEmail(),
                created.getCode(),
                created.getSubject());
        if (messageId != null && !messageId.isBlank()) {
            created.setEmailThread(messageId);
            ticketRepository.updateEmailThread(created.getId(), messageId);
        }

        return created;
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

    private User resolveActiveRequester(Long userId) {
        User user = ticketRepository.findUserById(userId)
                .orElseThrow(
                        () -> new IllegalArgumentException("User not found for solicitante with id: " + userId));
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("User for solicitante is inactive with id: " + userId);
        }
        String roleName = user.getRole() != null && user.getRole().getName() != null
                ? user.getRole().getName().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!ALLOWED_REQUESTER_ROLES.contains(roleName)) {
            throw new IllegalArgumentException(
                    "Solicitante role '" + roleName + "' is not allowed. Allowed roles: " + ALLOWED_REQUESTER_ROLES);
        }
        return user;
    }

    private User resolveDirectorForTicket(Long priorityId, Set<Category> categories) {
        Set<Long> requiredCategoryIds = categories.stream()
                .map(Category::getId)
                .collect(Collectors.toSet());

        List<User> directors = ticketRepository.findActiveDirectorsWithCompetencies();
        for (User director : directors) {
            if (!Boolean.TRUE.equals(director.getActive()) || director.getRole() == null
                    || director.getRole().getName() == null
                    || !ASSIGNED_DIRECTOR_ROLE.equalsIgnoreCase(director.getRole().getName().trim())) {
                continue;
            }
            boolean hasPriority = director.getPriorities() != null
                    && director.getPriorities().stream().anyMatch(p -> priorityId.equals(p.getId()));
            if (!hasPriority) {
                continue;
            }
            Set<Long> directorCategoryIds = director.getCategories() == null
                    ? Set.of()
                    : director.getCategories().stream().map(Category::getId).collect(Collectors.toSet());
            if (directorCategoryIds.containsAll(requiredCategoryIds)) {
                return director;
            }
        }
        throw new IllegalArgumentException(
                "No active DIRECTOR found assigned to priority id " + priorityId
                        + " and categories " + requiredCategoryIds);
    }

    private Priority resolveActivePriority(Long priorityId) {
        Priority priority = ticketRepository.findPriorityById(priorityId)
                .orElseThrow(() -> new IllegalArgumentException("Priority not found with id: " + priorityId));
        if (!Boolean.TRUE.equals(priority.getActive())) {
            throw new IllegalArgumentException("Priority is inactive with id: " + priorityId);
        }
        return priority;
    }

    private Set<Category> resolveActiveCategories(List<Long> rawIds) {
        List<Long> uniqueIds = new ArrayList<>(new LinkedHashSet<>(rawIds));
        List<Category> found = ticketRepository.findCategoriesByIds(uniqueIds);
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
}
