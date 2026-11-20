package com.tecnoweb.correo.modules.assignments.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import com.tecnoweb.correo.modules.assignments.repositories.AssignmentRepository;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Assignment;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.db.models.UserAssignment;
import com.tecnoweb.correo.shared.infra.email.SMTPService;

public class AssignmentService {

    public static final String STATUS_PENDING = "PENDIENTE";
    public static final String STATUS_APPROVED = "APROBADA";
    public static final String STATUS_REJECTED = "RECHAZADA";

    public static final String ORIGIN_TECHNICIAN_REQUEST = "SOLICITUD_TECNICO";
    public static final String ORIGIN_DIRECT_ASSIGNMENT = "ASIGNACION_DIRECTA";

    public static final String ROLE_REQUESTER = "SOLICITANTE";
    public static final String ROLE_ASSIGNED_TECH = "TECNICO_ASIGNADO";
    public static final String ROLE_APPROVER = "APROBADOR";

    public static final int MAX_REASON_LENGTH = 1000;
    public static final int MAX_STATUS_LENGTH = 20;

    public static final Set<String> ALLOWED_STATUSES = Set.of(STATUS_PENDING, STATUS_APPROVED, STATUS_REJECTED);
    private static final Set<String> SUPPORT_ROLES = Set.of("DIRECTOR", "TECNICO");
    private static final String DIRECTOR_ROLE = "DIRECTOR";
    private static final String TECHNICIAN_ROLE = "TECNICO";
    private static final String TICKET_STATUS_CLOSED = "CERRADO";

    public static final Set<String> REQUEST_ALLOWED_KEYS = Set.of("ticket", "tecnico", "motivo");
    public static final String REQUEST_SIGNATURE =
            "SOLICITAR_REASIGNACION[ticket: int, tecnico: int, motivo: string]";

    public static final Set<String> ASSIGN_ALLOWED_KEYS = Set.of("ticket", "tecnico", "motivo");
    public static final String ASSIGN_SIGNATURE =
            "ASIGNAR_TICKET[ticket: int, tecnico: int, motivo?: string]";

    public static final Set<String> RESOLVE_ALLOWED_KEYS = Set.of("id", "aprobada", "motivo");
    public static final String RESOLVE_SIGNATURE =
            "RESOLVER_REASIGNACION[id: int, aprobada: boolean, motivo?: string]";

    public static final Set<String> LIST_ALLOWED_KEYS = Set.of("estado", "ticket");
    public static final String LIST_SIGNATURE =
            "LIST_ASIGNACION[] or LIST_ASIGNACION[estado?: string, ticket?: int]";

    private static final String[] HEADERS = {
            "ID",
            "Ticket",
            "Origen",
            "Estado",
            "Solicitante",
            "Tecnico Asignado",
            "Aprobador",
            "Motivo Solicitud",
            "Motivo Resolucion",
            "Fecha Creacion",
            "Fecha Resolucion"
    };

    private final AssignmentRepository assignmentRepository;
    private final TicketRepository ticketRepository;
    private final SMTPService smtpService;

    public AssignmentService() {
        this(new AssignmentRepository(), new TicketRepository(), new SMTPService());
    }

    public AssignmentService(
            AssignmentRepository assignmentRepository,
            TicketRepository ticketRepository,
            SMTPService smtpService) {
        this.assignmentRepository = assignmentRepository;
        this.ticketRepository = ticketRepository;
        this.smtpService = smtpService;
    }

    public ResponseDTO requestReassignment(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, REQUEST_ALLOWED_KEYS, REQUEST_SIGNATURE);
            long ticketId = CommandInputValidator.requirePositiveLong(command, "ticket", REQUEST_SIGNATURE);
            long targetTechId = CommandInputValidator.requirePositiveLong(command, "tecnico", REQUEST_SIGNATURE);
            String reason = CommandInputValidator.requireString(command, "motivo", MAX_REASON_LENGTH, REQUEST_SIGNATURE);

            User requester = resolveActiveSender(command.getSender());
            if (!TECHNICIAN_ROLE.equals(normalizeRoleName(requester))) {
                return CommandInputValidator.errorResponse(
                        "Only active TECNICO users can execute SOLICITAR_REASIGNACION.");
            }

            Ticket ticket = ticketRepository.findByIdWithDetails(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Ticket not found with id: " + ticketId));
            validateTicketOpen(ticket);

            User currentTech = ticket.getAssignedTechnician();
            if (currentTech == null || !currentTech.getId().equals(requester.getId())) {
                return CommandInputValidator.errorResponse(
                        "Only the TECNICO currently assigned to ticket " + ticket.getCode()
                                + " can request a reassignment.");
            }

            if (assignmentRepository.existsPendingByTicketId(ticketId)) {
                return CommandInputValidator.errorResponse(
                        "Ticket " + ticket.getCode() + " already has a pending reassignment request.");
            }

            User proposedTech = resolveValidTargetTechnician(targetTechId, currentTech);

            LocalDateTime now = LocalDateTime.now();
            Assignment assignment = new Assignment();
            assignment.setTicket(ticket);
            assignment.setStatus(STATUS_PENDING);
            assignment.setOriginType(ORIGIN_TECHNICIAN_REQUEST);
            assignment.setRequestReason(reason);
            assignment.setCreatedAt(now);
            assignment.addParticipant(requester, ROLE_REQUESTER, now);
            assignment.addParticipant(proposedTech, ROLE_ASSIGNED_TECH, now);

            List<User> directors = assignmentRepository.findActiveDirectors();
            List<Notification> notifications = new ArrayList<>();
            for (User director : directors) {
                notifications.add(buildNotification(
                        director,
                        "SOLICITUD_REASIGNACION",
                        "Solicitud de reasignacion en " + ticket.getCode(),
                        formatUserName(requester) + " solicita reasignar el ticket " + ticket.getCode()
                                + " a " + formatUserName(proposedTech) + ". Motivo: " + reason,
                        ticket,
                        "ticket=" + ticket.getCode() + ";tecnico_propuesto=" + proposedTech.getId()));
            }

            Assignment created = assignmentRepository.createRequest(assignment, notifications);
            Assignment detailed = assignmentRepository.findByIdWithDetails(created.getId()).orElse(created);

            for (User director : directors) {
                if (director.getEmail() != null && !director.getEmail().isBlank()) {
                    smtpService.sendReassignmentRequested(
                            director.getEmail(),
                            detailed.getId(),
                            ticket.getCode(),
                            ticket.getSubject(),
                            formatUserName(requester),
                            formatUserName(proposedTech),
                            reason);
                }
            }

            return new ResponseDTO("Solicitud de Reasignacion Registrada", toTable(List.of(detailed)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO assignDirect(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, ASSIGN_ALLOWED_KEYS, ASSIGN_SIGNATURE);
            long ticketId = CommandInputValidator.requirePositiveLong(command, "ticket", ASSIGN_SIGNATURE);
            long targetTechId = CommandInputValidator.requirePositiveLong(command, "tecnico", ASSIGN_SIGNATURE);
            String reason = optionalValidatedReason(command, ASSIGN_SIGNATURE);

            User director = resolveActiveSender(command.getSender());
            if (!DIRECTOR_ROLE.equals(normalizeRoleName(director))) {
                return CommandInputValidator.errorResponse(
                        "Only active DIRECTOR users can execute ASIGNAR_TICKET.");
            }

            Ticket ticket = ticketRepository.findByIdWithDetails(ticketId)
                    .orElseThrow(() -> new IllegalArgumentException("Ticket not found with id: " + ticketId));
            validateTicketOpen(ticket);

            User previousTech = ticket.getAssignedTechnician();
            User targetTech = resolveValidTargetTechnician(targetTechId, previousTech);

            LocalDateTime now = LocalDateTime.now();
            String effectiveReason = reason != null ? reason : "Asignacion directa por Direccion";
            Assignment assignment = new Assignment();
            assignment.setTicket(ticket);
            assignment.setStatus(STATUS_APPROVED);
            assignment.setOriginType(ORIGIN_DIRECT_ASSIGNMENT);
            assignment.setRequestReason(effectiveReason);
            assignment.setResolutionReason(effectiveReason);
            assignment.setCreatedAt(now);
            assignment.setResolvedAt(now);
            assignment.addParticipant(director, ROLE_APPROVER, now);
            assignment.addParticipant(targetTech, ROLE_ASSIGNED_TECH, now);

            List<Notification> notifications = new ArrayList<>();
            notifications.add(buildNotification(
                    targetTech,
                    "TICKET_ASIGNADO",
                    "Ticket asignado: " + ticket.getCode(),
                    formatUserName(director) + " te ha asignado el ticket " + ticket.getCode()
                            + ". Motivo: " + effectiveReason,
                    ticket,
                    "ticket=" + ticket.getCode() + ";origen=" + ORIGIN_DIRECT_ASSIGNMENT));
            if (previousTech != null && !previousTech.getId().equals(targetTech.getId())) {
                notifications.add(buildNotification(
                        previousTech,
                        "TICKET_REASIGNADO",
                        "Ticket reasignado: " + ticket.getCode(),
                        formatUserName(director) + " reasigno el ticket " + ticket.getCode()
                                + " a " + formatUserName(targetTech) + ". Motivo: " + effectiveReason,
                        ticket,
                        "ticket=" + ticket.getCode() + ";nuevo_tecnico=" + targetTech.getId()));
            }

            Assignment created = assignmentRepository.createDirectAssignment(
                    ticketId, targetTechId, assignment, notifications);
            Assignment detailed = assignmentRepository.findByIdWithDetails(created.getId()).orElse(created);

            notifyAssignedParticipants(
                    ticket,
                    targetTech,
                    previousTech,
                    director,
                    effectiveReason);

            return new ResponseDTO("Ticket Asignado Directamente", toTable(List.of(detailed)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO resolveRequest(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, RESOLVE_ALLOWED_KEYS, RESOLVE_SIGNATURE);
            long assignmentId = CommandInputValidator.requirePositiveLong(command, "id", RESOLVE_SIGNATURE);
            boolean approved = CommandInputValidator.requireBoolean(command, "aprobada", RESOLVE_SIGNATURE);
            String resolutionReason = optionalValidatedReason(command, RESOLVE_SIGNATURE);

            User director = resolveActiveSender(command.getSender());
            if (!DIRECTOR_ROLE.equals(normalizeRoleName(director))) {
                return CommandInputValidator.errorResponse(
                        "Only active DIRECTOR users can execute RESOLVER_REASIGNACION.");
            }

            Assignment assignment = assignmentRepository.findByIdWithDetails(assignmentId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Assignment request not found with id: " + assignmentId));

            if (!STATUS_PENDING.equalsIgnoreCase(assignment.getStatus())) {
                return CommandInputValidator.errorResponse(
                        "Assignment #" + assignmentId + " is already in status " + assignment.getStatus() + ".");
            }

            Ticket ticket = assignment.getTicket();
            User requesterTech = findParticipantUser(assignment, ROLE_REQUESTER);
            User proposedTech = findParticipantUser(assignment, ROLE_ASSIGNED_TECH);

            if (approved) {
                validateTicketOpen(ticket);
                if (proposedTech == null) {
                    return CommandInputValidator.errorResponse(
                            "Assignment #" + assignmentId + " does not have a proposed technician.");
                }
                User refreshedTech = ticketRepository.findUserById(proposedTech.getId())
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Proposed technician not found with id: " + proposedTech.getId()));
                if (!Boolean.TRUE.equals(refreshedTech.getActive())) {
                    return CommandInputValidator.errorResponse(
                            "Proposed technician with id " + refreshedTech.getId() + " is inactive.");
                }
            }

            LocalDateTime now = LocalDateTime.now();
            String effectiveReason = resolutionReason != null
                    ? resolutionReason
                    : (approved ? "Solicitud aprobada por Direccion" : "Solicitud rechazada por Direccion");

            List<Notification> notifications = new ArrayList<>();
            if (approved) {
                if (proposedTech != null) {
                    notifications.add(buildNotification(
                            proposedTech,
                            "REASIGNACION_APROBADA",
                            "Ticket asignado: " + ticket.getCode(),
                            formatUserName(director) + " aprobo la reasignacion del ticket " + ticket.getCode()
                                    + " a tu cargo. Observacion: " + effectiveReason,
                            ticket,
                            "asignacion=" + assignmentId + ";ticket=" + ticket.getCode()));
                }
                if (requesterTech != null
                        && (proposedTech == null || !requesterTech.getId().equals(proposedTech.getId()))) {
                    notifications.add(buildNotification(
                            requesterTech,
                            "REASIGNACION_APROBADA",
                            "Solicitud aprobada: " + ticket.getCode(),
                            formatUserName(director) + " aprobo tu solicitud de reasignacion para el ticket "
                                    + ticket.getCode() + ". Observacion: " + effectiveReason,
                            ticket,
                            "asignacion=" + assignmentId + ";ticket=" + ticket.getCode()));
                }
            } else if (requesterTech != null) {
                notifications.add(buildNotification(
                        requesterTech,
                        "REASIGNACION_RECHAZADA",
                        "Solicitud rechazada: " + ticket.getCode(),
                        formatUserName(director) + " rechazo tu solicitud de reasignacion para el ticket "
                                + ticket.getCode() + ". Motivo: " + effectiveReason,
                        ticket,
                        "asignacion=" + assignmentId + ";ticket=" + ticket.getCode()));
            }

            assignmentRepository.resolveRequest(
                    assignmentId,
                    approved,
                    effectiveReason,
                    director.getId(),
                    proposedTech == null ? null : proposedTech.getId(),
                    now,
                    notifications);

            Assignment detailed = assignmentRepository.findByIdWithDetails(assignmentId).orElse(assignment);

            if (approved) {
                notifyAssignedParticipants(ticket, proposedTech, requesterTech, director, effectiveReason);
            } else if (requesterTech != null
                    && requesterTech.getEmail() != null
                    && !requesterTech.getEmail().isBlank()) {
                smtpService.sendReassignmentRejected(
                        requesterTech.getEmail(),
                        assignmentId,
                        ticket.getCode(),
                        ticket.getSubject(),
                        formatUserName(director),
                        effectiveReason);
            }

            String title = approved ? "Reasignacion Aprobada" : "Reasignacion Rechazada";
            return new ResponseDTO(title, toTable(List.of(detailed)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, LIST_ALLOWED_KEYS, LIST_SIGNATURE);
            String rawStatus = CommandInputValidator.optionalString(command, "estado", LIST_SIGNATURE);
            String statusFilter = null;
            if (rawStatus != null) {
                statusFilter = rawStatus.trim().toUpperCase(Locale.ROOT);
                if (!ALLOWED_STATUSES.contains(statusFilter)) {
                    throw new IllegalArgumentException(
                            "Invalid 'estado' value '" + rawStatus + "'. Allowed values: PENDIENTE, APROBADA, RECHAZADA.");
                }
            }
            Long ticketFilter = CommandInputValidator.optionalPositiveLong(command, "ticket", LIST_SIGNATURE);

            User sender = resolveActiveSender(command.getSender());
            if (sender.getRole() == null || !Boolean.TRUE.equals(sender.getRole().getInternal())) {
                return CommandInputValidator.errorResponse(
                        "Only active internal users (rol.es_interno=true) can execute LIST_ASIGNACION.");
            }

            Long participantFilter = DIRECTOR_ROLE.equals(normalizeRoleName(sender)) ? null : sender.getId();
            List<Assignment> assignments = assignmentRepository.findAllWithDetails(
                    statusFilter, ticketFilter, participantFilter);

            if (assignments.isEmpty()) {
                return new ResponseDTO("Asignaciones de Tickets", new String[0][0], null);
            }
            return new ResponseDTO("Asignaciones de Tickets", toTable(assignments), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private User resolveActiveSender(String senderEmail) {
        return ticketRepository.findActiveUserByEmail(senderEmail)
                .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + senderEmail));
    }

    private void validateTicketOpen(Ticket ticket) {
        if (ticket.getStatus() != null && TICKET_STATUS_CLOSED.equalsIgnoreCase(ticket.getStatus().trim())) {
            throw new IllegalArgumentException(
                    "Ticket " + ticket.getCode() + " is CERRADO and cannot be reassigned.");
        }
    }

    private User resolveValidTargetTechnician(long targetTechId, User currentTech) {
        User target = ticketRepository.findUserById(targetTechId)
                .orElseThrow(() -> new IllegalArgumentException("Technician not found with id: " + targetTechId));
        if (!Boolean.TRUE.equals(target.getActive())) {
            throw new IllegalArgumentException("Target technician is inactive with id: " + targetTechId);
        }
        String targetRole = normalizeRoleName(target);
        if (!SUPPORT_ROLES.contains(targetRole) || target.getRole() == null
                || !Boolean.TRUE.equals(target.getRole().getInternal())) {
            throw new IllegalArgumentException(
                    "Target user with id " + targetTechId + " must have an active internal support role (TECNICO or DIRECTOR).");
        }
        if (currentTech != null && currentTech.getId() != null && currentTech.getId().equals(target.getId())) {
            throw new IllegalArgumentException(
                    "Target technician with id " + targetTechId + " is already assigned to this ticket.");
        }
        return target;
    }

    private String optionalValidatedReason(CommandDTO command, String signature) {
        String reason = CommandInputValidator.optionalString(command, "motivo", signature);
        if (reason != null && reason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException(
                    "Parameter 'motivo' exceeds maximum length of " + MAX_REASON_LENGTH + " characters.");
        }
        return reason;
    }

    private void notifyAssignedParticipants(
            Ticket ticket,
            User newTech,
            User previousTech,
            User director,
            String reason) {
        String directorName = formatUserName(director);
        String newTechName = formatUserName(newTech);
        if (newTech != null && newTech.getEmail() != null && !newTech.getEmail().isBlank()) {
            smtpService.sendTicketAssigned(
                    newTech.getEmail(),
                    ticket.getCode(),
                    ticket.getSubject(),
                    newTechName,
                    directorName,
                    reason,
                    true);
        }
        if (previousTech != null
                && (newTech == null || !previousTech.getId().equals(newTech.getId()))
                && previousTech.getEmail() != null
                && !previousTech.getEmail().isBlank()) {
            smtpService.sendTicketAssigned(
                    previousTech.getEmail(),
                    ticket.getCode(),
                    ticket.getSubject(),
                    newTechName,
                    directorName,
                    reason,
                    false);
        }
    }

    private Notification buildNotification(
            User recipient,
            String type,
            String title,
            String message,
            Ticket ticket,
            String data) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setType(type);
        notification.setTitle(truncate(title, 191));
        notification.setMessage(message);
        notification.setTicket(ticket);
        notification.setData(truncate(data, 255));
        notification.setRead(Boolean.FALSE);
        return notification;
    }

    private User findParticipantUser(Assignment assignment, String role) {
        if (assignment == null || assignment.getParticipants() == null) {
            return null;
        }
        Optional<UserAssignment> match = assignment.getParticipants().stream()
                .filter(p -> role.equalsIgnoreCase(p.getParticipationRole()))
                .findFirst();
        return match.map(UserAssignment::getUser).orElse(null);
    }

    private String[][] toTable(List<Assignment> assignments) {
        String[][] rows = new String[assignments.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < assignments.size(); i++) {
            Assignment assignment = assignments.get(i);
            User requester = findParticipantUser(assignment, ROLE_REQUESTER);
            User assignedTech = findParticipantUser(assignment, ROLE_ASSIGNED_TECH);
            User approver = findParticipantUser(assignment, ROLE_APPROVER);

            rows[i + 1] = new String[] {
                    assignment.getId() == null ? "" : String.valueOf(assignment.getId()),
                    assignment.getTicket() == null ? "" : CommandInputValidator.nullSafe(assignment.getTicket().getCode()),
                    CommandInputValidator.nullSafe(assignment.getOriginType()),
                    CommandInputValidator.nullSafe(assignment.getStatus()),
                    formatUserName(requester),
                    formatUserName(assignedTech),
                    formatUserName(approver),
                    CommandInputValidator.nullSafe(assignment.getRequestReason()),
                    CommandInputValidator.nullSafe(assignment.getResolutionReason()),
                    CommandInputValidator.formatTimestamp(assignment.getCreatedAt()),
                    CommandInputValidator.formatTimestamp(assignment.getResolvedAt())
            };
        }
        return rows;
    }

    private String normalizeRoleName(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return "";
        }
        return user.getRole().getName().trim().toUpperCase(Locale.ROOT);
    }

    private String formatUserName(User user) {
        if (user == null) {
            return "";
        }
        String firstName = CommandInputValidator.nullSafe(user.getName()).trim();
        String lastName = CommandInputValidator.nullSafe(user.getLastName()).trim();
        String fullName = (firstName + " " + lastName).trim();
        return fullName.isEmpty() ? CommandInputValidator.nullSafe(user.getEmail()) : fullName;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }
}
