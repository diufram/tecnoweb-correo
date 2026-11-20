package com.tecnoweb.correo.modules.faq.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.conversations.repositories.ConversationRepository;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.faq.repositories.FaqRepository;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.ConversationMessage;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.llm.AsistenteLlm;
import com.tecnoweb.correo.shared.infra.llm.MensajeChat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BotServiceTest {

    private static final String EMAIL = "ana@uagrm.edu.bo";

    private FakeConversationRepo conversations;
    private FakeAsistente asistente;
    private BotService bot;

    @BeforeEach
    void setUp() {
        User user = new User();
        user.setId(1L);
        user.setEmail(EMAIL);
        user.setActive(true);

        Faq password = buildFaq("Olvide mi contrasena", "Usa el enlace de recuperacion.");
        Faq classroom = buildFaq("No puedo ingresar al aula virtual", "Revisa tu usuario y limpia la cache.");

        conversations = new FakeConversationRepo();
        asistente = new FakeAsistente();
        UserService userService = new UserService(
                new UserRepository(() -> null) {
                    @Override
                    public Optional<User> findByEmailIgnoreCase(String email) {
                        return Optional.of(user);
                    }
                },
                null,
                null,
                null);
        FaqService faqService = new FaqService(
                new FaqRepository(() -> null) {
                    @Override
                    public List<Faq> findAll(Boolean activeFilter) {
                        return List.of(password, classroom);
                    }
                },
                userService);
        ConversationService conversationService = new ConversationService(conversations, userService);
        bot = new BotService(faqService, conversationService, userService, asistente);
    }

    @Test
    void answersWithTheModelReplyAndStartsConversation() {
        asistente.reply = Optional.of("Claro, usa el enlace de recuperacion.");

        ResponseDTO response = ask(true, "Olvide mi contrasena");

        assertNull(response.getError());
        assertEquals("Claro, usa el enlace de recuperacion.", answerOf(response));
        assertTrue(response.getSectionSubtitle().contains("INSERT_TICKET["));
        assertNull(conversations.lastConversationId);
        assertEquals(1, conversations.exchanges);
    }

    @Test
    void sendsAllFaqsToTheModelInTheInstructions() {
        ask(true, "Hola");

        assertTrue(asistente.instructions.contains("Olvide mi contrasena"));
        assertTrue(asistente.instructions.contains("Usa el enlace de recuperacion."));
        assertTrue(asistente.instructions.contains("No puedo ingresar al aula virtual"));
    }

    @Test
    void sendsRecentHistoryAndNewTextWhenContinuing() {
        conversations.latestId = 7L;
        conversations.recent = List.of(
                message(BotService.ORIGIN_USER, "tengo problemas para iniciar sesion"),
                message(BotService.ORIGIN_BOT, "Que te ocurre exactamente?"));

        ask(false, "no recuerdo mi clave");

        assertEquals(7L, conversations.lastConversationId);
        assertEquals(
                List.of(
                        MensajeChat.deUsuario("tengo problemas para iniciar sesion"),
                        MensajeChat.deAsistente("Que te ocurre exactamente?"),
                        MensajeChat.deUsuario("no recuerdo mi clave")),
                asistente.messages);
    }

    @Test
    void sendsOnlyTheNewTextWhenStartingConversation() {
        ask(true, "Hola");

        assertEquals(List.of(MensajeChat.deUsuario("Hola")), asistente.messages);
    }

    @Test
    void usesFallbackWhenModelIsUnavailable() {
        asistente.reply = Optional.empty();

        ResponseDTO response = ask(true, "Olvide mi contrasena");

        assertEquals(BotService.FALLBACK_ANSWER, answerOf(response));
        assertEquals(1, conversations.exchanges);
    }

    @Test
    void doesNotCallTheModelWhenHourlyLimitIsReached() {
        conversations.sentLastHour = BotService.MAX_QUERIES_PER_HOUR;

        ResponseDTO response = ask(true, "Olvide mi contrasena");

        assertEquals(BotService.RATE_LIMIT_ANSWER, answerOf(response));
        assertNull(asistente.instructions);
        assertEquals(0, conversations.exchanges);
    }

    @Test
    void cutsLongModelReplyAtTheLastFullSentence() {
        String sentence = "Esta es una oracion de ejemplo bastante larga para llenar el limite. ";
        asistente.reply = Optional.of(sentence.repeat(10));

        String answer = answerOf(ask(true, "Hola"));

        assertTrue(answer.length() <= BotService.MAX_ANSWER_LENGTH);
        assertTrue(answer.endsWith("."));
    }

    @Test
    void instructionsRestrictScopeLengthAndRepetition() {
        ask(true, "Hola");

        assertTrue(asistente.instructions.contains(BotService.OFF_TOPIC_ANSWER));
        assertTrue(asistente.instructions.contains("maximo 2 oraciones"));
        assertTrue(asistente.instructions.contains("Nunca repitas una pregunta"));
    }

    @Test
    void responseHintMentionsResolvedAndTicketCommands() {
        ResponseDTO response = ask(true, "Hola");

        assertTrue(response.getSectionSubtitle().contains("BOT_RESUELTO[]"));
        assertTrue(response.getSectionSubtitle().contains("INSERT_TICKET["));
    }

    @Test
    void marksLatestConversationAsResolved() {
        conversations.latestId = 7L;

        ResponseDTO response = resolve();

        assertNull(response.getError());
        assertEquals("Conversacion Resuelta", response.getTitle());
        assertEquals(7L, conversations.resolvedId);
    }

    @Test
    void resolvingFailsWithoutPreviousConversation() {
        ResponseDTO response = resolve();

        assertNotNull(response.getError());
        assertNull(conversations.resolvedId);
    }

    @Test
    void resolvingFailsWhenLatestConversationHasTicket() {
        conversations.latestId = 7L;
        conversations.latestHasTicket = true;

        ResponseDTO response = resolve();

        assertNotNull(response.getError());
        assertNull(conversations.resolvedId);
    }

    @Test
    void failsWhenContinuingWithoutPreviousConversation() {
        ResponseDTO response = ask(false, "contraseña");

        assertNotNull(response.getError());
        assertTrue(response.getError().contains("nueva=true"));
    }

    private ResponseDTO resolve() {
        return bot.markResolved(Lexer.parse("BOT_RESUELTO[]").withSender(EMAIL));
    }

    private ResponseDTO ask(boolean isNew, String text) {
        return bot.ask(Lexer.parse(
                "BOT_PREGUNTAR[nueva=" + isNew + ", texto=\"" + text + "\"]").withSender(EMAIL));
    }

    private static String answerOf(ResponseDTO response) {
        return response.getData()[1][1];
    }

    private static Faq buildFaq(String question, String answer) {
        Faq faq = new Faq();
        faq.setQuestion(question);
        faq.setAnswer(answer);
        return faq;
    }

    private static ConversationMessage message(String origin, String content) {
        ConversationMessage message = new ConversationMessage();
        message.setOrigin(origin);
        message.setContent(content);
        return message;
    }

    private static class FakeAsistente implements AsistenteLlm {
        Optional<String> reply = Optional.of("respuesta del modelo");
        String instructions;
        List<MensajeChat> messages;

        @Override
        public Optional<String> responder(String instrucciones, List<MensajeChat> mensajes) {
            this.instructions = instrucciones;
            this.messages = mensajes;
            return reply;
        }
    }

    private static class FakeConversationRepo extends ConversationRepository {
        Long latestId;
        boolean latestHasTicket;
        Long resolvedId;
        List<ConversationMessage> recent = List.of();
        Long lastConversationId;
        int exchanges;
        long sentLastHour;

        FakeConversationRepo() {
            super(() -> null);
        }

        @Override
        public Optional<Conversation> findLatestByUserId(Long userId) {
            if (latestId == null) {
                return Optional.empty();
            }
            Conversation conversation = new Conversation();
            conversation.setId(latestId);
            if (latestHasTicket) {
                conversation.setTicket(new Ticket());
            }
            return Optional.of(conversation);
        }

        @Override
        public void markResolved(Long conversationId) {
            resolvedId = conversationId;
        }

        @Override
        public long countUserMessagesSince(Long userId, String origin, LocalDateTime since) {
            return sentLastHour;
        }

        @Override
        public List<ConversationMessage> findRecentMessages(Long conversationId, int limit) {
            return recent;
        }

        @Override
        public Long saveExchange(
                Long conversationId, User user, String userContent, String botContent,
                String userOrigin, String botOrigin) {
            lastConversationId = conversationId;
            exchanges++;
            return conversationId == null ? 1L : conversationId;
        }
    }
}
