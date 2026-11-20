package com.tecnoweb.correo.modules.faq.services;

import com.tecnoweb.correo.modules.faq.repositories.FaqRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.validation.CommandInputValidator;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class FaqService {

    public static final int MAX_QUESTION_LENGTH = 255;
    public static final int MAX_ANSWER_LENGTH = 255;
    public static final String LIST_SIGNATURE = "LIST_FAQ[] or LIST_FAQ[activo: boolean] or LIST_FAQ[todos: boolean]";
    public static final String SHOW_SIGNATURE = "SHOW_FAQ[id: int]";
    public static final String INSERT_SIGNATURE = "INSERT_FAQ[pregunta: string, respuesta: string]";
    public static final String UPDATE_SIGNATURE =
            "UPDATE_FAQ[id: int, pregunta: string, respuesta: string, activo?: boolean]";
    public static final String DELETE_SIGNATURE = "DELETE_FAQ[id: int]";

    private static final String[] HEADERS = {"ID", "Question", "Answer", "Active", "Created At"};
    private static final String INTERNAL_ONLY_ERROR = "Only internal roles can manage FAQs";

    private final FaqRepository faqRepository;
    private final UserService userService;

    public FaqService() {
        this(new FaqRepository(), new UserService());
    }

    public FaqService(FaqRepository faqRepository) {
        this(faqRepository, new UserService());
    }

    public FaqService(FaqRepository faqRepository, UserService userService) {
        this.faqRepository = faqRepository;
        this.userService = userService;
    }

    public List<Faq> findAllActive() {
        return faqRepository.findAll(Boolean.TRUE);
    }

    public ResponseDTO list(CommandDTO command) {
        try {
            requireInternalSender(command);
            Boolean activeFilter = CommandInputValidator.parseActiveFilter(command, LIST_SIGNATURE);
            List<Faq> faqs = faqRepository.findAll(activeFilter);
            String title = resolveListTitle(activeFilter);
            if (faqs.isEmpty()) {
                return new ResponseDTO(title, new String[0][0], null);
            }
            return new ResponseDTO(title, toTable(faqs), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO show(CommandDTO command) {
        try {
            requireInternalSender(command);
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), SHOW_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", SHOW_SIGNATURE);
            Optional<Faq> faq = faqRepository.findById(id);
            if (faq.isEmpty()) {
                return CommandInputValidator.errorResponse("FAQ not found with id: " + id);
            }
            return new ResponseDTO("FAQ Details", toTable(List.of(faq.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO create(CommandDTO command) {
        try {
            User sender = requireInternalSender(command);
            CommandInputValidator.rejectUnknownKeys(command, Set.of("pregunta", "respuesta"), INSERT_SIGNATURE);
            String question = CommandInputValidator.requireString(
                    command, "pregunta", MAX_QUESTION_LENGTH, INSERT_SIGNATURE);
            String answer = CommandInputValidator.requireString(
                    command, "respuesta", MAX_ANSWER_LENGTH, INSERT_SIGNATURE);

            if (faqRepository.findByQuestionIgnoreCase(question).isPresent()) {
                return CommandInputValidator.errorResponse("A FAQ already exists with question: " + question);
            }

            Faq faq = new Faq();
            faq.setUser(sender);
            faq.setQuestion(question);
            faq.setAnswer(answer);
            faq.setActive(Boolean.TRUE);

            Faq created = faqRepository.create(faq);
            return new ResponseDTO("FAQ Created", toTable(List.of(created)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO update(CommandDTO command) {
        try {
            requireInternalSender(command);
            CommandInputValidator.rejectUnknownKeys(
                    command, Set.of("id", "pregunta", "respuesta", "activo"), UPDATE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", UPDATE_SIGNATURE);
            Optional<Faq> existingOpt = faqRepository.findById(id);
            if (existingOpt.isEmpty()) {
                return CommandInputValidator.errorResponse("FAQ not found with id: " + id);
            }

            String question = CommandInputValidator.requireString(
                    command, "pregunta", MAX_QUESTION_LENGTH, UPDATE_SIGNATURE);
            String answer = CommandInputValidator.requireString(
                    command, "respuesta", MAX_ANSWER_LENGTH, UPDATE_SIGNATURE);
            Optional<Faq> duplicate = faqRepository.findByQuestionIgnoreCase(question);
            if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
                return CommandInputValidator.errorResponse("Another FAQ already uses question: " + question);
            }

            Faq existing = existingOpt.get();
            existing.setQuestion(question);
            existing.setAnswer(answer);
            Boolean active = CommandInputValidator.optionalBoolean(command, "activo", UPDATE_SIGNATURE);
            if (active != null) {
                existing.setActive(active);
            }

            Faq updated = faqRepository.update(existing);
            return new ResponseDTO("FAQ Updated", toTable(List.of(updated)), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    public ResponseDTO deactivate(CommandDTO command) {
        try {
            requireInternalSender(command);
            CommandInputValidator.rejectUnknownKeys(command, Set.of("id"), DELETE_SIGNATURE);
            long id = CommandInputValidator.requirePositiveLong(command, "id", DELETE_SIGNATURE);
            Optional<Faq> deactivated = faqRepository.deactivate(id);
            if (deactivated.isEmpty()) {
                return CommandInputValidator.errorResponse("FAQ not found with id: " + id);
            }
            return new ResponseDTO("FAQ Deactivated", toTable(List.of(deactivated.get())), null);
        } catch (IllegalArgumentException ex) {
            return CommandInputValidator.errorResponse(ex.getMessage());
        }
    }

    private User requireInternalSender(CommandDTO command) {
        return userService.findActiveInternalByEmail(command.getSender())
                .orElseThrow(() -> new IllegalArgumentException(INTERNAL_ONLY_ERROR));
    }

    private String resolveListTitle(Boolean activeFilter) {
        if (activeFilter == null) {
            return "All FAQs";
        }
        return activeFilter ? "Active FAQs" : "Inactive FAQs";
    }

    private String[][] toTable(List<Faq> faqs) {
        String[][] rows = new String[faqs.size() + 1][HEADERS.length];
        rows[0] = HEADERS;
        for (int i = 0; i < faqs.size(); i++) {
            Faq faq = faqs.get(i);
            rows[i + 1] = new String[] {
                    faq.getId() == null ? "" : String.valueOf(faq.getId()),
                    CommandInputValidator.nullSafe(faq.getQuestion()),
                    CommandInputValidator.nullSafe(faq.getAnswer()),
                    String.valueOf(Boolean.TRUE.equals(faq.getActive())),
                    CommandInputValidator.formatTimestamp(faq.getCreatedAt())
            };
        }
        return rows;
    }
}
