package com.tecnoweb.correo.modules.notifications.services;

import com.tecnoweb.correo.modules.notifications.repositories.NotificationRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Assignment;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NotificationService {

    public static final String TYPE_TICKET_ASSIGNED = "TICKET_ASIGNADO";
    public static final String TYPE_SUPPORT_REPLY = "RESPUESTA_SOPORTE";
    public static final String TYPE_CLIENT_REPLY = "RESPUESTA_CLIENTE";
    public static final String TYPE_STATUS_CHANGED = "CAMBIO_ESTADO_TICKET";
    public static final String TYPE_REASSIGNMENT_REQUEST = "SOLICITUD_REASIGNACION";
    public static final String TYPE_REASSIGNMENT_APPROVED = "REASIGNACION_APROBADA";
    public static final String TYPE_REASSIGNMENT_REJECTED = "REASIGNACION_RECHAZADA";
    public static final String TYPE_PENDING_REMINDER = "RECORDATORIO_PENDIENTE";

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 10;

    public static final Set<String> LIST_ALLOWED_KEYS = Set.of("page", "limit");
    public static final String LIST_SIGNATURE =
            "LIST_NOTIFICACION[] or LIST_NOTIFICACION[page?: int, limit?: int]";

    private static final String DIRECTOR_ROLE = "DIRECTOR";
    private static final int MAX_TITLE_LENGTH = 191;
    private static final int MAX_DATA_LENGTH = 255;

    private static final Pattern JSON_PAIR_PATTERN = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*(\"((?:\\\\.|[^\"])*)\"|[^,}\\s]+)");

    private static final Map<String, String> SPANISH_JSON_LABELS = buildSpanishJsonLabels();

    private static final String[] HEADERS = {
            "ID",
            "Usuario",
            "Tipo",
            "Titulo",
            "Mensaje",
            "Ticket",
            "Datos",
            "Fecha Creacion"
    };

    private final NotificationRepository notificationRepository;
    private final UserService userService;

    public NotificationService() {
        this(new NotificationRepository(), new UserService());
    }

    public NotificationService(NotificationRepository notificationRepository, UserService userService) {
        this.notificationRepository = notificationRepository;
        this.userService = userService;
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, LIST_ALLOWED_KEYS, LIST_SIGNATURE);
            int page = CommandInputValidator.optionalPositiveInt(
                    command, "page", DEFAULT_PAGE, Integer.MAX_VALUE, LIST_SIGNATURE);
            int limit = CommandInputValidator.optionalPositiveInt(
                    command, "limit", DEFAULT_LIMIT, MAX_LIMIT, LIST_SIGNATURE);

            User sender = resolveActiveSender(command.getSender());
            Long userIdFilter = isDirector(sender) ? null : sender.getId();

            long totalNotifications = notificationRepository.countByUserId(userIdFilter);
            int totalPages = totalNotifications == 0 ? 1 : (int) Math.ceil((double) totalNotifications / limit);
            List<Notification> pageItems = notificationRepository.findPageWithDetails(userIdFilter, page, limit);

            String[][] table = pageItems.isEmpty() ? new String[0][0] : toTable(pageItems);
            ResponseDTO response = new ResponseDTO("Notificaciones", table, null);
            response.setSectionSubtitle(
                    buildPaginationSubtitle(page, limit, totalPages, totalNotifications, pageItems.size()));
            return response;
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public Notification createNotification(
            User recipient,
            String type,
            String title,
            String message,
            Ticket ticket,
            String jsonData) {
        if (recipient == null) {
            return null;
        }
        Notification notification = buildNotification(recipient, type, title, message, ticket, jsonData);
        return notificationRepository.create(notification);
    }

    public List<Notification> createNotifications(List<Notification> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return List.of();
        }
        for (Notification notification : notifications) {
            if (notification != null) {
                notification.setRead(Boolean.FALSE);
                notification.setReadAt(null);
            }
        }
        return notificationRepository.createAll(notifications);
    }

    public void notifyTicketAssigned(Ticket ticket, User assignedTech, User requester) {
        if (ticket == null || assignedTech == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String requesterName = formatUserName(requester);
        String title = "Nuevo Ticket Asignado: " + code;
        String message = "Se te ha asignado el ticket " + code
                + " (" + CommandInputValidator.nullSafe(ticket.getSubject()) + ")"
                + (requesterName.isEmpty() ? "." : " solicitado por " + requesterName + ".");
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"codigo\":\"" + escapeJson(code) + "\"}";
        createNotification(assignedTech, TYPE_TICKET_ASSIGNED, title, message, ticket, jsonData);
    }

    public void notifySupportReply(Ticket ticket, String supportName) {
        if (ticket == null || ticket.getRequester() == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String actor = (supportName == null || supportName.isBlank()) ? "Equipo de Soporte" : supportName.trim();
        String status = CommandInputValidator.nullSafe(ticket.getStatus());
        String title = "Nueva respuesta en tu ticket: " + code;
        String message = actor + " respondio a tu ticket " + code + ".";
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"codigo\":\"" + escapeJson(code)
                + "\",\"estado\":\"" + escapeJson(status) + "\"}";
        createNotification(ticket.getRequester(), TYPE_SUPPORT_REPLY, title, message, ticket, jsonData);
    }

    public void notifyClientReply(Ticket ticket, String clientName) {
        if (ticket == null || ticket.getAssignedTechnician() == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String actor = (clientName == null || clientName.isBlank()) ? "El cliente" : clientName.trim();
        String status = CommandInputValidator.nullSafe(ticket.getStatus());
        String title = "Respuesta del cliente en ticket: " + code;
        String message = actor + " envio una nueva respuesta en el ticket " + code + ".";
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"codigo\":\"" + escapeJson(code)
                + "\",\"estado\":\"" + escapeJson(status) + "\"}";
        createNotification(ticket.getAssignedTechnician(), TYPE_CLIENT_REPLY, title, message, ticket, jsonData);
    }

    public void notifyTicketStatusChanged(
            Ticket ticket,
            String previousStatus,
            User actor,
            String actorName) {
        if (ticket == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String oldStatus = CommandInputValidator.nullSafe(previousStatus);
        String newStatus = CommandInputValidator.nullSafe(ticket.getStatus());
        String responsible = (actorName == null || actorName.isBlank()) ? formatUserName(actor) : actorName.trim();
        if (responsible.isEmpty()) {
            responsible = "Equipo de Soporte";
        }

        String title = "Estado actualizado: " + code + " (" + newStatus + ")";
        String message = "El ticket " + code + " cambio de estado " + oldStatus + " a " + newStatus
                + " por " + responsible + ".";
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"codigo\":\"" + escapeJson(code)
                + "\",\"estado_anterior\":\"" + escapeJson(oldStatus)
                + "\",\"nuevo_estado\":\"" + escapeJson(newStatus) + "\"}";

        List<Notification> notifications = new ArrayList<>();
        if (ticket.getRequester() != null) {
            notifications.add(buildNotification(
                    ticket.getRequester(), TYPE_STATUS_CHANGED, title, message, ticket, jsonData));
        }
        User assignedTech = ticket.getAssignedTechnician();
        if (assignedTech != null
                && (actor == null || assignedTech.getId() == null || !assignedTech.getId().equals(actor.getId()))) {
            notifications.add(buildNotification(
                    assignedTech, TYPE_STATUS_CHANGED, title, message, ticket, jsonData));
        }
        createNotifications(notifications);
    }

    public void notifyReassignmentRequested(
            Assignment assignment,
            Ticket ticket,
            List<User> directors,
            String requesterName,
            String proposedTechName) {
        if (ticket == null || directors == null || directors.isEmpty()) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String title = "Solicitud de Reasignación: " + code;
        String message = requesterName + " solicitó reasignar el ticket a " + proposedTechName + ".";
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"reasignacion_id\":" + jsonId(assignment == null ? null : assignment.getId()) + "}";

        List<Notification> notifications = new ArrayList<>(directors.size());
        for (User director : directors) {
            if (director != null) {
                notifications.add(buildNotification(
                        director, TYPE_REASSIGNMENT_REQUEST, title, message, ticket, jsonData));
            }
        }
        createNotifications(notifications);
    }

    public void notifyReassignmentApproved(
            Assignment assignment,
            Ticket ticket,
            User newTech,
            User previousTech,
            String directorName,
            String reason) {
        if (ticket == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String safeReason = CommandInputValidator.nullSafe(reason);
        String jsonData = "{\"ticket_id\":" + jsonId(ticket.getId())
                + ",\"reasignacion_id\":" + jsonId(assignment == null ? null : assignment.getId()) + "}";

        List<Notification> notifications = new ArrayList<>();
        if (newTech != null) {
            notifications.add(buildNotification(
                    newTech,
                    TYPE_REASSIGNMENT_APPROVED,
                    "Ticket Reasignado a tu cargo: " + code,
                    "La Dirección te ha asignado el ticket " + code + ". Motivo: " + safeReason + ".",
                    ticket,
                    jsonData));
        }
        if (previousTech != null
                && (newTech == null || previousTech.getId() == null || !previousTech.getId().equals(newTech.getId()))) {
            notifications.add(buildNotification(
                    previousTech,
                    TYPE_REASSIGNMENT_APPROVED,
                    "Solicitud aprobada: " + code,
                    directorName + " aprobó la reasignación del ticket " + code + ". Motivo: " + safeReason + ".",
                    ticket,
                    jsonData));
        }
        createNotifications(notifications);
    }

    public void notifyReassignmentRejected(
            Ticket ticket,
            User requesterTech,
            String reason) {
        if (ticket == null || requesterTech == null) {
            return;
        }
        String code = CommandInputValidator.nullSafe(ticket.getCode());
        String safeReason = CommandInputValidator.nullSafe(reason);
        String title = "Reasignación Denegada: " + code;
        String message = "Tu solicitud de reasignación fue rechazada. Motivo: " + safeReason;
        String jsonData = "{\"motivo\":\"" + escapeJson(safeReason) + "\"}";
        createNotification(requesterTech, TYPE_REASSIGNMENT_REJECTED, title, message, ticket, jsonData);
    }

    public static String parseDatosJsonToSpanish(String rawData) {
        if (rawData == null || rawData.isBlank()) {
            return "-";
        }
        String trimmed = rawData.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            Matcher matcher = JSON_PAIR_PATTERN.matcher(trimmed);
            List<String> formattedPairs = new ArrayList<>();
            while (matcher.find()) {
                String rawKey = matcher.group(1).trim();
                String rawValue = matcher.group(3) != null
                        ? unescapeJsonString(matcher.group(3))
                        : matcher.group(2).trim();
                String spanishLabel = translateKeyToSpanish(rawKey);
                formattedPairs.add(spanishLabel + ": " + rawValue);
            }
            if (!formattedPairs.isEmpty()) {
                return String.join(" | ", formattedPairs);
            }
        }
        if (trimmed.contains("=")) {
            String[] segments = trimmed.split(";");
            List<String> pairs = new ArrayList<>();
            for (String segment : segments) {
                int eq = segment.indexOf('=');
                if (eq > 0) {
                    String key = segment.substring(0, eq).trim();
                    String val = segment.substring(eq + 1).trim();
                    pairs.add(translateKeyToSpanish(key) + ": " + val);
                }
            }
            if (!pairs.isEmpty()) {
                return String.join(" | ", pairs);
            }
        }
        return trimmed;
    }

    private static String translateKeyToSpanish(String key) {
        if (key == null || key.isBlank()) {
            return "Dato";
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        String mapped = SPANISH_JSON_LABELS.get(normalized);
        if (mapped != null) {
            return mapped;
        }
        String humanized = normalized.replace('_', ' ').trim();
        return Character.toUpperCase(humanized.charAt(0)) + humanized.substring(1);
    }

    private static Map<String, String> buildSpanishJsonLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("ticket_id", "ID Ticket");
        labels.put("reasignacion_id", "ID Reasignacion");
        labels.put("asignacion", "ID Asignacion");
        labels.put("ticket", "Ticket");
        labels.put("codigo", "Codigo");
        labels.put("motivo", "Motivo");
        labels.put("total_pendientes", "Total Pendientes");
        labels.put("horas_limite", "Horas Limite");
        labels.put("total", "Total");
        labels.put("sin_asignar", "Sin Asignar");
        labels.put("estado", "Estado");
        labels.put("estado_anterior", "Estado Anterior");
        labels.put("nuevo_estado", "Nuevo Estado");
        labels.put("prioridad", "Prioridad");
        labels.put("origen", "Origen");
        labels.put("tecnico_propuesto", "ID Tecnico Propuesto");
        labels.put("nuevo_tecnico", "ID Nuevo Tecnico");
        return Map.copyOf(labels);
    }

    private Notification buildNotification(
            User recipient,
            String type,
            String title,
            String message,
            Ticket ticket,
            String jsonData) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setType(truncate(type, 60));
        notification.setTitle(truncate(title, MAX_TITLE_LENGTH));
        notification.setMessage(message == null ? "" : message);
        notification.setTicket(ticket);
        notification.setData(truncate(jsonData, MAX_DATA_LENGTH));
        notification.setRead(Boolean.FALSE);
        notification.setReadAt(null);
        return notification;
    }

    private String[][] toTable(List<Notification> notifications) {
        String[][] rows = new String[notifications.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < notifications.size(); i++) {
            Notification n = notifications.get(i);
            String ticketCode = n.getTicket() != null && n.getTicket().getCode() != null
                    ? n.getTicket().getCode()
                    : (n.getTicket() != null && n.getTicket().getId() != null
                            ? String.valueOf(n.getTicket().getId())
                            : "-");
            rows[i + 1] = new String[] {
                    n.getId() == null ? "" : String.valueOf(n.getId()),
                    formatUserName(n.getUser()),
                    CommandInputValidator.nullSafe(n.getType()),
                    CommandInputValidator.nullSafe(n.getTitle()),
                    CommandInputValidator.nullSafe(n.getMessage()),
                    ticketCode,
                    parseDatosJsonToSpanish(n.getData()),
                    CommandInputValidator.formatTimestamp(n.getCreatedAt())
            };
        }
        return rows;
    }

    private String buildPaginationSubtitle(
            int page,
            int limit,
            int totalPages,
            long totalNotifications,
            int showingCount) {
        if (totalNotifications == 0) {
            return "Notificaciones: no existen notificaciones registradas.";
        }
        String base = "Notificaciones (mas recientes primero): Pagina " + page + " de " + totalPages
                + " (mostrando " + showingCount + " de " + totalNotifications + " notificaciones).";
        if (page < totalPages) {
            return base + " Siguiente pagina: LIST_NOTIFICACION[page=" + (page + 1) + ", limit=" + limit + "]";
        }
        return base;
    }

    private User resolveActiveSender(String senderEmail) {
        if (userService == null) {
            throw new IllegalArgumentException("Servicio de usuarios no disponible.");
        }
        return userService.findActiveByEmail(senderEmail)
                .orElseThrow(() -> new IllegalArgumentException("Usuario activo no encontrado: " + senderEmail));
    }

    private boolean isDirector(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return false;
        }
        return DIRECTOR_ROLE.equalsIgnoreCase(user.getRole().getName().trim());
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

    private static String jsonId(Long id) {
        return id == null ? "null" : String.valueOf(id);
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String unescapeJsonString(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\\"", "\"").replace("\\\\", "\\");
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }
}
