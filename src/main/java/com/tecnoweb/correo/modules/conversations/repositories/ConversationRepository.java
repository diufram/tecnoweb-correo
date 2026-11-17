package com.tecnoweb.correo.modules.conversations.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.ConversationMessage;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Persistence repository for {@link Conversation} and {@link ConversationMessage}
 * (tables {@code conversacion} and {@code mensaje}).
 */
public class ConversationRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public ConversationRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public ConversationRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public Optional<Conversation> findById(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Conversation.class, id)));
    }

    public Optional<Conversation> findLatestByUserId(Long userId) {
        return executeRead(em -> em.createQuery(
                        "SELECT c FROM Conversation c WHERE c.user.id = :userId ORDER BY c.id DESC",
                        Conversation.class)
                .setParameter("userId", userId)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    /**
     * The {@code limit} most recent messages of the conversation, in chronological order.
     */
    public List<ConversationMessage> findRecentMessages(Long conversationId, int limit) {
        List<ConversationMessage> latestFirst = executeRead(em -> em.createQuery(
                        "SELECT m FROM ConversationMessage m WHERE m.conversation.id = :id "
                                + "ORDER BY m.orderIndex DESC",
                        ConversationMessage.class)
                .setParameter("id", conversationId)
                .setMaxResults(limit)
                .getResultList());
        List<ConversationMessage> chronological = new ArrayList<>(latestFirst);
        Collections.reverse(chronological);
        return chronological;
    }

    /**
     * Number of messages the user sent (with the given origin) since {@code since}.
     */
    public long countUserMessagesSince(Long userId, String origin, LocalDateTime since) {
        return executeRead(em -> em.createQuery(
                        "SELECT COUNT(m) FROM ConversationMessage m "
                                + "WHERE m.conversation.user.id = :userId AND m.origin = :origin "
                                + "AND m.createdAt >= :since",
                        Long.class)
                .setParameter("userId", userId)
                .setParameter("origin", origin)
                .setParameter("since", since)
                .getSingleResult());
    }

    /**
     * Latest conversation of the user that is not yet linked to a ticket.
     */
    public Optional<Conversation> findLatestWithoutTicketByUserId(Long userId) {
        return executeRead(em -> em.createQuery(
                        "SELECT c FROM Conversation c WHERE c.user.id = :userId "
                                + "AND NOT EXISTS (SELECT t.id FROM Ticket t WHERE t.conversation = c) "
                                + "ORDER BY c.id DESC",
                        Conversation.class)
                .setParameter("userId", userId)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    /**
     * Appends the user message and the bot reply to a conversation, creating it when
     * {@code conversationId} is {@code null}. Returns the conversation id.
     */
    public Long saveExchange(
            Long conversationId,
            User user,
            String userContent,
            String botContent,
            String userOrigin,
            String botOrigin) {
        return executeWrite(em -> {
            Conversation conversation;
            if (conversationId == null) {
                conversation = new Conversation();
                conversation.setUser(em.getReference(User.class, user.getId()));
                em.persist(conversation);
            } else {
                conversation = em.find(Conversation.class, conversationId);
            }
            Long nextOrder = em.createQuery(
                            "SELECT COALESCE(MAX(m.orderIndex), 0) FROM ConversationMessage m "
                                    + "WHERE m.conversation.id = :id",
                            Integer.class)
                    .setParameter("id", conversation.getId())
                    .getSingleResult()
                    .longValue();
            em.persist(buildMessage(conversation, (int) (nextOrder + 1), userContent, userOrigin));
            em.persist(buildMessage(conversation, (int) (nextOrder + 2), botContent, botOrigin));
            em.flush();
            return conversation.getId();
        });
    }

    private ConversationMessage buildMessage(Conversation conversation, int order, String content, String origin) {
        ConversationMessage message = new ConversationMessage();
        message.setConversation(conversation);
        message.setOrderIndex(order);
        message.setContent(content);
        message.setOrigin(origin);
        return message;
    }

    private <T> T executeRead(Function<EntityManager, T> work) {
        EntityManager em = entityManagerSupplier.get();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    private <T> T executeWrite(Function<EntityManager, T> work) {
        EntityManager em = entityManagerSupplier.get();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }
}
