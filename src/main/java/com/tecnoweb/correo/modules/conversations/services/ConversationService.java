package com.tecnoweb.correo.modules.conversations.services;

import com.tecnoweb.correo.modules.conversations.repositories.ConversationRepository;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Conversation inbox ({@code LIST_CONVERSACION}) and audit of the bot resolutions
 * ({@code AUDITAR_BOT}). Internal roles see everything; other users only their own conversations.
 */
public class ConversationService {

    public static final String LIST_SIGNATURE =
            "LIST_CONVERSACION[] or LIST_CONVERSACION[resuelto: boolean, ticket: boolean]";
    public static final String AUDIT_SIGNATURE = "AUDITAR_BOT[]";

    private static final String[] LIST_HEADERS = {"ID", "User", "Messages", "Resolved by Bot", "Ticket", "Created At"};
    private static final String[] AUDIT_HEADERS = {"Metric", "Value"};
    private static final String INTERNAL_ONLY_ERROR = "Only internal roles can audit the bot";

    private final ConversationRepository conversationRepository;

    public ConversationService() {
        this(new ConversationRepository());
    }

    public ConversationService(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of("resuelto", "ticket"), LIST_SIGNATURE);
            Boolean resolved = CommandInputValidator.optionalBoolean(command, "resuelto", LIST_SIGNATURE);
            Boolean hasTicket = CommandInputValidator.optionalBoolean(command, "ticket", LIST_SIGNATURE);
            User sender = requireActiveSender(command);

            Long ownerFilter = isInternal(sender) ? null : sender.getId();
            List<Conversation> conversations =
                    conversationRepository.findAllWithDetails(resolved, hasTicket, ownerFilter);
            if (conversations.isEmpty()) {
                return new ResponseDTO("Conversations", new String[0][0], null);
            }
            return new ResponseDTO(
                    "Conversations",
                    toTable(conversations, conversationRepository.countMessagesByConversation()),
                    null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO audit(CommandDTO command) {
        try {
            CommandInputValidator.rejectUnknownKeys(command, Set.of(), AUDIT_SIGNATURE);
            if (!isInternal(requireActiveSender(command))) {
                return CommandInputValidator.errorResponse(INTERNAL_ONLY_ERROR);
            }

            List<Conversation> conversations = conversationRepository.findAllWithDetails(null, null, null);
            long escalated = conversations.stream().filter(c -> c.getTicket() != null).count();
            long resolvedByBot = conversations.stream()
                    .filter(c -> c.getTicket() == null && Boolean.TRUE.equals(c.getResolved()))
                    .count();
            long total = conversations.size();
            long open = total - escalated - resolvedByBot;

            return new ResponseDTO("Bot Audit", new String[][] {
                    AUDIT_HEADERS,
                    {"Total conversations", String.valueOf(total)},
                    {"Resolved by bot", String.valueOf(resolvedByBot)},
                    {"Escalated to ticket", String.valueOf(escalated)},
                    {"Open", String.valueOf(open)},
                    {"Bot resolution rate", formatRate(resolvedByBot, total)}
            }, null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private User requireActiveSender(CommandDTO command) {
        return conversationRepository.findActiveUserWithRole(command.getSender())
                .orElseThrow(() -> new IllegalArgumentException("Active user not found: " + command.getSender()));
    }

    private static boolean isInternal(User user) {
        return user.getRole() != null && Boolean.TRUE.equals(user.getRole().getInternal());
    }

    private static String formatRate(long resolvedByBot, long total) {
        double rate = total == 0 ? 0.0 : resolvedByBot * 100.0 / total;
        return String.format(Locale.ROOT, "%.1f%%", rate);
    }

    private static String[][] toTable(List<Conversation> conversations, Map<Long, Long> messageCounts) {
        String[][] rows = new String[conversations.size() + 1][LIST_HEADERS.length];
        rows[0] = LIST_HEADERS;
        for (int i = 0; i < conversations.size(); i++) {
            Conversation conversation = conversations.get(i);
            rows[i + 1] = new String[] {
                    String.valueOf(conversation.getId()),
                    formatUser(conversation.getUser()),
                    String.valueOf(messageCounts.getOrDefault(conversation.getId(), 0L)),
                    String.valueOf(Boolean.TRUE.equals(conversation.getResolved())),
                    conversation.getTicket() == null ? "-" : conversation.getTicket().getCode(),
                    CommandInputValidator.formatTimestamp(conversation.getCreatedAt())
            };
        }
        return rows;
    }

    private static String formatUser(User user) {
        if (user == null) {
            return "-";
        }
        String fullName = (CommandInputValidator.nullSafe(user.getName()) + " "
                + CommandInputValidator.nullSafe(user.getLastName())).trim();
        return fullName + " <" + user.getEmail() + ">";
    }
}
