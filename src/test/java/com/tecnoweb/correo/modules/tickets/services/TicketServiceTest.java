package com.tecnoweb.correo.modules.tickets.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categories.repositories.CategoryRepository;
import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.conversations.repositories.ConversationRepository;
import com.tecnoweb.correo.modules.conversations.services.ConversationService;
import com.tecnoweb.correo.modules.priorities.repositories.PriorityRepository;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.tickets.dto.CreateTicketDTO;
import com.tecnoweb.correo.modules.tickets.repositories.TicketRepository;
import com.tecnoweb.correo.modules.users.repositories.UserRepository;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.command.Lexer;
import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Conversation;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.TicketAttachment;
import com.tecnoweb.correo.shared.infra.db.models.TicketMessage;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.IncomingAttachment;
import com.tecnoweb.correo.shared.infra.email.IncomingMailMessage;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TicketServiceTest {

    private static TicketService buildTicketService(
            InMemoryTicketRepository repository,
            RecordingSmtpService smtpService,
            TicketAttachmentStorageService storageService,
            InMemoryConversationRepository conversationRepo) {
        UserService userService = repository.buildUserService();
        PriorityService priorityService = repository.buildPriorityService();
        CategoryService categoryService = repository.buildCategoryService();
        ConversationService conversationService = conversationRepo == null
                ? null
                : new ConversationService(conversationRepo, userService);
        return new TicketService(
                repository,
                smtpService,
                storageService,
                userService,
                priorityService,
                categoryService,
                conversationService,
                null);
    }

    private static TicketService buildTicketService(
            InMemoryTicketRepository repository,
            RecordingSmtpService smtpService) {
        return buildTicketService(
                repository,
                smtpService,
                new TicketAttachmentStorageService(),
                new InMemoryConversationRepository());
    }

    @Test
    void insertTicketCommandRequiresDescription() {
        TicketService service = buildTicketService(
                new InMemoryTicketRepository(),
                new RecordingSmtpService(),
                new TicketAttachmentStorageService(),
                new InMemoryConversationRepository());

        ResponseDTO response = service.createFromCommand(Lexer.parse(
                "INSERT_TICKET[asunto=\"No puedo entrar\", categoria=[1], prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));

        assertNotNull(response.getError());
        assertTrue(response.getError().contains("descripcion"));
    }

    @Test
    void insertTicketCommandEndToEndSupportsArrayCategoriesFallbackTechnicianAndOptionalConversation() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        InMemoryConversationRepository conversationRepo = new InMemoryConversationRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = buildTicketService(
                repository, smtpService, new TicketAttachmentStorageService(), conversationRepo);

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null);

        ResponseDTO createdResp = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Error al subir examen\", descripcion=\"Falla el PDF\", categoria=[1,2], prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));
        assertNull(createdResp.getError());
        assertEquals("Ticket Created", createdResp.getTitle());
        assertEquals("TCK-00001", createdResp.getData()[1][0]);
        assertEquals("Ana Perez", createdResp.getData()[1][1]);
        assertEquals("Carlos Rojas", createdResp.getData()[1][2]);
        assertEquals("Acceso Moodle, Examenes", createdResp.getData()[1][4]);
        assertNull(repository.tickets.get(0).getConversation());
        assertEquals("docente@uagrm.edu.bo", smtpService.lastRecipient);
        assertEquals(List.of("director@uagrm.edu.bo", "pedro@uagrm.edu.bo"), smtpService.lastCcRecipients);

        ResponseDTO fallbackResp = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Consulta general\", descripcion=\"Necesito ayuda\", categorias=[1], prioridad=2]")
                .withSender("estudiante@uagrm.edu.bo"));
        assertNull(fallbackResp.getError());
        assertEquals("TCK-00002", fallbackResp.getData()[1][0]);
        assertEquals("Pedro Tec", fallbackResp.getData()[1][2]);
        assertEquals("estudiante@uagrm.edu.bo", smtpService.lastRecipient);
        assertEquals(List.of("pedro@uagrm.edu.bo"), smtpService.lastCcRecipients);

        Conversation convDocente = conversationRepo.addConversation(10L, repository.users.get(1L), null);
        ResponseDTO autoLinked = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Con conversacion auto\", descripcion=\"Seguimiento\", categoria=[1], prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));
        assertNull(autoLinked.getError());
        Ticket linkedTicket = repository.tickets.get(2);
        assertNotNull(linkedTicket.getConversation());
        assertEquals(10L, linkedTicket.getConversation().getId());
        convDocente.setTicket(linkedTicket);

        ResponseDTO duplicateConv = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Reuso\", descripcion=\"Intento\", categoria=[1], prioridad=1, conversacion=10]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(duplicateConv.getError());
        assertTrue(duplicateConv.getError().contains("already linked"));

        conversationRepo.addConversation(11L, repository.users.get(3L), null);
        ResponseDTO otherUserConv = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Ajena\", descripcion=\"Intento\", categoria=[1], prioridad=1, conversacion=11]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(otherUserConv.getError());
        assertTrue(otherUserConv.getError().contains("does not belong"));

        ResponseDTO scalarCategory = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Escalar\", descripcion=\"Debe fallar\", categoria=1, prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(scalarCategory.getError());
        assertTrue(scalarCategory.getError().contains("non-empty integer array"));

        ResponseDTO emptyCategory = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Vacio\", descripcion=\"Debe fallar\", categoria=[], prioridad=1]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(emptyCategory.getError());
        assertTrue(emptyCategory.getError().contains("non-empty integer array"));

        ResponseDTO internalSender = analyzer.dispatch(Lexer.parse(
                "INSERT_TICKET[asunto=\"Interno\", descripcion=\"No permitido\", categoria=[1], prioridad=1]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(internalSender.getError());
        assertTrue(internalSender.getError().contains("es_interno=false"));
    }

    @Test
    void createsTicketAssigningFirstMatchingDirectorAndValidRequesterRole() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = buildTicketService(repository, smtpService);

        CreateTicketDTO firstDto = new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "No puedo ingresar a Moodle",
                "Al iniciar sesion muestra error 403 en la plataforma."
        );

        Ticket first = service.create(firstDto);

        assertEquals("TCK-00001", first.getCode());
        assertEquals("EN_ESPERA", first.getStatus());
        assertEquals("No puedo ingresar a Moodle", first.getSubject());
        assertEquals("Al iniciar sesion muestra error 403 en la plataforma.", first.getDescription());
        assertEquals(1L, first.getRequester().getId());
        assertEquals(2L, first.getAssignedTechnician().getId());
        assertEquals("DIRECTOR", first.getAssignedTechnician().getRole().getName());
        assertEquals(1L, first.getPriority().getId());
        assertEquals(2, first.getCategories().size());
        assertNotNull(first.getCreatedAt());
        assertNotNull(first.getUpdatedAt());
        assertNull(first.getRespondedAt());
        assertNull(first.getResolvedAt());
        assertNull(first.getClosedAt());
        assertEquals("<tck-00001.test-id@mail.test>", first.getEmailThread());

        assertEquals("docente@uagrm.edu.bo", smtpService.lastRecipient);
        assertEquals("TCK-00001", smtpService.lastTicketCode);
        assertEquals("No puedo ingresar a Moodle", smtpService.lastTicketSubject);

        Ticket second = service.create(new CreateTicketDTO(
                3L,
                null,
                1L,
                List.of(1L),
                "Error al subir examen",
                "El archivo PDF excede el limite."
        ));
        assertEquals("TCK-00002", second.getCode());

        Ticket third = service.create(new CreateTicketDTO(
                4L,
                null,
                1L,
                List.of(2L),
                "Consulta de acceso",
                "No puedo registrarme como visitante."
        ));
        assertEquals("TCK-00003", third.getCode());
    }

    @Test
    void rejectsDisallowedRequesterRoleAndMissingMatchingSupportUser() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = buildTicketService(repository, smtpService);

        IllegalArgumentException badRole = assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(5L, null, 1L, List.of(1L), "Asunto", "Descripcion")));
        assertTrue(badRole.getMessage().contains("es_interno=false"));

        IllegalArgumentException noSupport = assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 3L, List.of(1L), "Asunto", "Descripcion")));
        assertTrue(noSupport.getMessage().contains("No active DIRECTOR or TECNICO"));
    }

    @Test
    void validatesAllRequiredFieldsInCreateTicketDto() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService service = buildTicketService(repository, smtpService);

        assertThrows(IllegalArgumentException.class, () -> service.create(null));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(null, null, 1L, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, -5L, 1L, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, null, List.of(1L), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(), "Asunto", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(1L), "   ", "Descripcion")));

        assertThrows(IllegalArgumentException.class, () -> service.create(
                new CreateTicketDTO(1L, null, 1L, List.of(1L), "Asunto", "")));
    }

    @Test
    void listsTicketsViaListTicketCommandWithAllExpectedColumns() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = buildTicketService(repository, smtpService);

        ticketService.create(new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "Acceso bloqueado",
                "Problema interno detallado"
        ));

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null
        );

        ResponseDTO response = analyzer.dispatch(Lexer.parse("LIST_TICKET[]"));
        assertNull(response.getError());
        assertEquals("Tickets", response.getTitle());
        assertEquals(2, response.getData().length);

        String[] headers = response.getData()[0];
        assertEquals(11, headers.length);
        assertEquals("Codigo", headers[0]);
        assertEquals("Solicitante", headers[1]);
        assertEquals("Tecnico", headers[2]);
        assertEquals("Prioridad", headers[3]);
        assertEquals("Categorias", headers[4]);
        assertEquals("Asunto", headers[5]);
        assertEquals("Estado", headers[6]);
        assertEquals("Fecha Creacion", headers[7]);
        assertEquals("Fecha Respuesta", headers[8]);
        assertEquals("Fecha Cierre", headers[9]);
        assertEquals("Fecha Resuelto", headers[10]);

        String[] row = response.getData()[1];
        assertEquals("TCK-00001", row[0]);
        assertEquals("Ana Perez", row[1]);
        assertEquals("Carlos Rojas", row[2]);
        assertEquals("Alta", row[3]);
        assertEquals("Acceso Moodle, Examenes", row[4]);
        assertEquals("Acceso bloqueado", row[5]);
        assertEquals("EN_ESPERA", row[6]);
        assertTrue(!row[7].isEmpty());
        assertEquals("", row[8]);
        assertEquals("", row[9]);
        assertEquals("", row[10]);

        ResponseDTO invalidParam = analyzer.dispatch(Lexer.parse("LIST_TICKET[id=1]"));
        assertNotNull(invalidParam.getError());
        assertTrue(invalidParam.getError().contains("Unknown parameter 'id'"));
    }

    @Test
    void matchesThreadByMessageIdSavesExternalReplyAndAttachmentsInPathDir(@TempDir Path tempDir) throws Exception {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketAttachmentStorageService storageService = new TicketAttachmentStorageService(tempDir);
        TicketService ticketService = buildTicketService(
                repository, smtpService, storageService, new InMemoryConversationRepository());

        Ticket created = ticketService.create(new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "No puedo ingresar a Moodle",
                "Al iniciar sesion muestra error 403."
        ));

        byte[] pdfBytes = "PDF-EVIDENCE".getBytes();
        IncomingMailMessage externalReply = new IncomingMailMessage(
                "externo@gmail.com",
                "Maria Externo",
                "Re: [TCK-00001] No puedo ingresar a Moodle",
                "<msg-ext-001@mail.gmail.com>",
                List.of(created.getEmailThread()),
                "Envio evidencia en PDF.",
                List.of(new IncomingAttachment("evidencia.pdf", "pdf", "application/pdf", pdfBytes))
        );

        Optional<ResponseDTO> replyResponse = ticketService.handleIncomingReply(externalReply);
        assertTrue(replyResponse.isPresent());
        assertNull(replyResponse.get().getError());
        assertEquals("CLIENTE_ESPERANDO_RESPUESTA", created.getStatus());
        assertEquals(1, repository.messages.size());

        TicketMessage savedExt = repository.messages.get(0);
        assertNull(savedExt.getUser());
        assertEquals("CLIENTE", savedExt.getSenderType());
        assertEquals("EMAIL", savedExt.getSourceChannel());
        assertEquals("externo@gmail.com", savedExt.getSenderEmail());
        assertEquals("Maria Externo", savedExt.getSenderName());
        assertEquals("<msg-ext-001@mail.gmail.com>", savedExt.getEmailMessageId());
        assertEquals(1, savedExt.getAttachments().size());

        TicketAttachment savedAttachment = savedExt.getAttachments().get(0);
        assertEquals("evidencia.pdf", savedAttachment.getOriginalName());
        assertEquals("pdf", savedAttachment.getExtension());
        assertTrue(savedAttachment.getStoredName().endsWith(".pdf"));
        Path storedFile = Path.of(savedAttachment.getStoredPath());
        assertTrue(Files.exists(storedFile));
        assertEquals(tempDir.toAbsolutePath().normalize(), storedFile.getParent());
        assertEquals("PDF-EVIDENCE", Files.readString(storedFile));

        IncomingMailMessage supportReply = new IncomingMailMessage(
                "director@uagrm.edu.bo",
                null,
                "Re: Respuesta sin codigo",
                "<msg-dir-002@tecnoweb.org.bo>",
                List.of("<msg-ext-001@mail.gmail.com>"),
                "Revisado, por favor intenta nuevamente.",
                List.of()
        );

        Optional<ResponseDTO> supportResponse = ticketService.handleIncomingReply(supportReply);
        assertTrue(supportResponse.isPresent());
        assertNull(supportResponse.get().getError());
        assertEquals("ESPERANDO_POR_CLIENTE", created.getStatus());
        assertNotNull(created.getRespondedAt());
        assertEquals(2, repository.messages.size());

        TicketMessage savedSupport = repository.messages.get(1);
        assertNotNull(savedSupport.getUser());
        assertEquals("SOPORTE", savedSupport.getSenderType());
        assertEquals("Carlos Rojas", savedSupport.getSenderName());
        assertTrue(savedSupport.getAttachments().isEmpty());

        created.setStatus("CERRADO");
        IncomingMailMessage closedReply = new IncomingMailMessage(
                "externo@gmail.com",
                "Maria Externo",
                "Re: Cerrado",
                "<msg-ext-003@mail.gmail.com>",
                List.of(created.getEmailThread()),
                "Hola?",
                List.of()
        );
        Optional<ResponseDTO> closedResponse = ticketService.handleIncomingReply(closedReply);
        assertTrue(closedResponse.isPresent());
        assertNotNull(closedResponse.get().getError());
        assertTrue(closedResponse.get().getError().contains("CERRADO"));
    }

    @Test
    void showsTicketDetailsWithPaginatedRecentMessagesAndOutlookUserFormat(@TempDir Path tempDir) {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketAttachmentStorageService storageService = new TicketAttachmentStorageService(tempDir);
        TicketService ticketService = buildTicketService(
                repository, smtpService, storageService, new InMemoryConversationRepository());

        Ticket created = ticketService.create(new CreateTicketDTO(
                1L,
                null,
                1L,
                List.of(1L, 2L),
                "No puedo ingresar a Moodle",
                "Al iniciar sesion muestra error 403."
        ));

        for (int i = 1; i <= 5; i++) {
            boolean fromSupport = (i % 2 == 0);
            String senderEmail = fromSupport ? "director@uagrm.edu.bo" : "externo@gmail.com";
            String senderName = fromSupport ? null : "Maria Externo";
            List<IncomingAttachment> attachments = i == 5
                    ? List.of(new IncomingAttachment("captura_final.png", "png", "image/png", new byte[] { 1, 2 }))
                    : List.of();
            ticketService.handleIncomingReply(new IncomingMailMessage(
                    senderEmail,
                    senderName,
                    "Re: [TCK-00001] No puedo ingresar a Moodle",
                    "<msg-" + i + "@mail.test>",
                    List.of(created.getEmailThread()),
                    "Mensaje #" + i,
                    attachments
            ));
            repository.messages.get(i - 1).setCreatedAt(LocalDateTime.of(2026, 11, 16, 10, i));
        }

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null
        );

        ResponseDTO page1 = analyzer.dispatch(Lexer.parse("SHOW_TICKET[id=1, page=1, limit=2]"));
        assertNull(page1.getError());
        assertEquals("Ticket TCK-00001", page1.getTitle());
        assertNotNull(page1.getSummaryFields());
        assertEquals("TCK-00001", page1.getSummaryFields().get("Codigo"));
        assertEquals("cliente esperando respuesta", page1.getSummaryFields().get("Estado"));
        assertEquals("Ana Perez<docente@uagrm.edu.bo>", page1.getSummaryFields().get("Solicitante"));
        assertEquals("Carlos Rojas<director@uagrm.edu.bo>", page1.getSummaryFields().get("Tecnico Asignado"));
        assertTrue(!page1.getSummaryFields().containsKey("correo_hilo"));
        assertTrue(page1.getSectionSubtitle().contains("Pagina 1 de 3"));
        assertTrue(page1.getSectionSubtitle().contains("SHOW_TICKET[id=1, page=2, limit=2]"));

        assertEquals(3, page1.getData().length);
        assertEquals("Mensaje #5", page1.getData()[1][5]);
        assertEquals("Maria Externo<externo@gmail.com>", page1.getData()[1][2]);
        assertEquals("captura_final.png", page1.getData()[1][6]);
        assertTrue(!page1.getData()[1][6].contains(".png,") && !page1.getData()[1][6].contains(tempDir.toString()));
        assertEquals("Mensaje #4", page1.getData()[2][5]);
        assertEquals("Carlos Rojas<director@uagrm.edu.bo>", page1.getData()[2][2]);

        ResponseDTO page2 = analyzer.dispatch(Lexer.parse("SHOW_TICKET[id=1, page=2, limit=2]"));
        assertNull(page2.getError());
        assertEquals(3, page2.getData().length);
        assertEquals("Mensaje #3", page2.getData()[1][5]);
        assertEquals("Mensaje #2", page2.getData()[2][5]);

        ResponseDTO limitExceeded = analyzer.dispatch(Lexer.parse("SHOW_TICKET[id=1, page=1, limit=51]"));
        assertNotNull(limitExceeded.getError());
        assertTrue(limitExceeded.getError().contains("cannot exceed 50"));

        ResponseDTO notFound = analyzer.dispatch(Lexer.parse("SHOW_TICKET[id=999]"));
        assertNotNull(notFound.getError());
        assertTrue(notFound.getError().contains("Ticket not found with id: 999"));
    }

    @Test
    void ticketResponseCommandUpdatesStatePersistsReplyChainsThreadAndEnforcesSupportPermissions() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        InMemoryConversationRepository conversationRepo = new InMemoryConversationRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = buildTicketService(
                repository, smtpService, new TicketAttachmentStorageService(), conversationRepo);

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null);

        Ticket ticketDirector = ticketService.create(new CreateTicketDTO(
                1L, null, 1L, List.of(1L, 2L), "Error en los laboratorios", "No funciona el laboratorio"));
        Ticket ticketTech = ticketService.create(new CreateTicketDTO(
                3L, null, 2L, List.of(1L), "Consulta general", "Ayuda con aula"));

        ResponseDTO directorResp = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Ya revisamos el laboratorio TCK-00001, prueba ingresar.\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(directorResp.getError());
        assertEquals("Respuesta registrada en Ticket TCK-00001", directorResp.getTitle());
        assertEquals("ESPERANDO_POR_CLIENTE", ticketDirector.getStatus());
        assertNotNull(ticketDirector.getRespondedAt());
        LocalDateTime firstRespondedAt = ticketDirector.getRespondedAt();
        assertEquals("docente@uagrm.edu.bo", smtpService.lastReplyRecipient);
        assertEquals(List.of("pedro@uagrm.edu.bo"), smtpService.lastReplyCcRecipients);
        assertEquals(ticketDirector.getEmailThread(), smtpService.lastReplyInReplyTo);
        assertEquals("Ya revisamos el laboratorio TCK-00001, prueba ingresar.", smtpService.lastReplyBody);
        assertEquals(1, repository.messages.size());
        assertEquals("SOPORTE", repository.messages.get(0).getSenderType());
        assertEquals("EMAIL", repository.messages.get(0).getSourceChannel());
        assertEquals("<tck-00001.reply.test-id@mail.test>", repository.messages.get(0).getEmailMessageId());

        IncomingMailMessage commandWithCode = new IncomingMailMessage(
                "director@uagrm.edu.bo",
                "Carlos Rojas",
                "TICKET_RESPONSE[id=1, response=\"Seguimiento TCK-00001\"]",
                "<cmd-001@mail.test>",
                List.of(),
                "",
                List.of());
        assertTrue(ticketService.handleIncomingReply(commandWithCode).isEmpty());

        ResponseDTO unassignedTechResp = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Intento sin asignacion\"]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNotNull(unassignedTechResp.getError());
        assertTrue(unassignedTechResp.getError().contains("assigned TECNICO"));

        ResponseDTO assignedTechResp = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=2, response=\"Listo, ya habilite tu acceso.\"]")
                .withSender("pedro@uagrm.edu.bo"));
        assertNull(assignedTechResp.getError());
        assertEquals("ESPERANDO_POR_CLIENTE", ticketTech.getStatus());
        assertEquals("estudiante@uagrm.edu.bo", smtpService.lastReplyRecipient);
        assertEquals(List.of(), smtpService.lastReplyCcRecipients);

        ResponseDTO secondResp = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Confirmame si ya ingresaste.\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNull(secondResp.getError());
        assertEquals(firstRespondedAt, ticketDirector.getRespondedAt());

        ResponseDTO clientDenied = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Soy cliente\"]")
                .withSender("docente@uagrm.edu.bo"));
        assertNotNull(clientDenied.getError());
        assertTrue(clientDenied.getError().contains("DIRECTOR or TECNICO"));

        ticketDirector.setStatus("CERRADO");
        ResponseDTO closedResp = analyzer.dispatch(Lexer.parse(
                "TICKET_RESPONSE[id=1, response=\"Ya cerrado\"]")
                .withSender("director@uagrm.edu.bo"));
        assertNotNull(closedResp.getError());
        assertTrue(closedResp.getError().contains("CERRADO"));
    }

    @Test
    void cleansQuotedGmailAndOutlookHistoryOnIncomingReplyAndShowTicket() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = buildTicketService(repository, smtpService);

        Ticket created = ticketService.create(new CreateTicketDTO(
                1L, null, 1L, List.of(1L), "Error en los laboratorios", "Necesito que funcione el laboratorio"));

        String gmailSpanishBody = "Buenas tardes, como va mi caso? El vie, 20 nov 2026 a la(s) 2:03 a.m., "
                + "<grupo10sa@tecnoweb.org.bo> escribió: > Mesa de ayuda > > Apertura de ticket TCK-00001 > "
                + "Se inicio la incidencia: Error en los laboratorios >";

        Optional<ResponseDTO> replyResp = ticketService.handleIncomingReply(new IncomingMailMessage(
                "docente@uagrm.edu.bo",
                "Ruperto Delgado",
                "Re: TCK-00001:Error en los laboratorios",
                "<msg-gmail-es@mail.gmail.com>",
                List.of(created.getEmailThread()),
                gmailSpanishBody,
                List.of()));
        assertTrue(replyResp.isPresent());
        assertNull(replyResp.get().getError());
        assertEquals("Buenas tardes, como va mi caso?", repository.messages.get(0).getMessageBody());

        TicketMessage legacyMsg = new TicketMessage();
        legacyMsg.setId(99L);
        legacyMsg.setTicket(created);
        legacyMsg.setSenderType("CLIENTE");
        legacyMsg.setSourceChannel("EMAIL");
        legacyMsg.setSenderEmail("docente@uagrm.edu.bo");
        legacyMsg.setSenderName("Ruperto Delgado");
        legacyMsg.setMessageBody("Gracias, quedo atento.\n\nOn Fri, Nov 20, 2026 at 2:03 AM Support <soporte@uagrm.edu.bo> wrote:\n> Texto viejo");
        legacyMsg.setCreatedAt(LocalDateTime.now().plusMinutes(1));
        repository.messages.add(legacyMsg);

        ResponseDTO shown = ticketService.show(Lexer.parse("SHOW_TICKET[id=1]"));
        assertNull(shown.getError());
        assertEquals("Gracias, quedo atento.", shown.getData()[1][5]);
        assertEquals("Buenas tardes, como va mi caso?", shown.getData()[2][5]);
    }

    @Test
    void resolveAndCloseTicketCommandsUseStatePatternAndRequireInternalRole() {
        InMemoryTicketRepository repository = new InMemoryTicketRepository();
        InMemoryConversationRepository conversationRepo = new InMemoryConversationRepository();
        RecordingSmtpService smtpService = new RecordingSmtpService();
        TicketService ticketService = buildTicketService(
                repository, smtpService, new TicketAttachmentStorageService(), conversationRepo);

        LexicalAnalyzer analyzer = new LexicalAnalyzer(
                new CategoryService(null),
                new PriorityService(null),
                new RoleService(null),
                new UserService(null),
                ticketService,
                smtpService,
                () -> null);

        Ticket ticket = ticketService.create(new CreateTicketDTO(
                1L, null, 1L, List.of(1L), "Error en laboratorio", "No carga Moodle"));

        ResponseDTO externalResolve = analyzer.dispatch(
                Lexer.parse("RESOLVER_TICKET[id=1]").withSender("docente@uagrm.edu.bo"));
        assertNotNull(externalResolve.getError());
        assertTrue(externalResolve.getError().contains("es_interno=true"));

        ResponseDTO externalClose = analyzer.dispatch(
                Lexer.parse("CERRAR_TICKET[id=1]").withSender("docente@uagrm.edu.bo"));
        assertNotNull(externalClose.getError());
        assertTrue(externalClose.getError().contains("es_interno=true"));

        ResponseDTO resolvedResp = analyzer.dispatch(
                Lexer.parse("RESOLVER_TICKET[id=1]").withSender("pedro@uagrm.edu.bo"));
        assertNull(resolvedResp.getError());
        assertEquals("Ticket Resuelto", resolvedResp.getTitle());
        assertEquals("RESUELTO", ticket.getStatus());
        assertNotNull(ticket.getResolvedAt());
        assertEquals("docente@uagrm.edu.bo", smtpService.lastStatusRecipient);
        assertEquals("RESUELTO", smtpService.lastStatusChanged);
        assertEquals(ticket.getEmailThread(), smtpService.lastStatusInReplyTo);

        ResponseDTO closedResp = analyzer.dispatch(
                Lexer.parse("CERRAR_TICKET[id=1]").withSender("director@uagrm.edu.bo"));
        assertNull(closedResp.getError());
        assertEquals("Ticket Cerrado", closedResp.getTitle());
        assertEquals("CERRADO", ticket.getStatus());
        assertNotNull(ticket.getClosedAt());
        assertEquals("CERRADO", smtpService.lastStatusChanged);

        ResponseDTO resolveClosed = analyzer.dispatch(
                Lexer.parse("RESOLVER_TICKET[id=1]").withSender("director@uagrm.edu.bo"));
        assertNotNull(resolveClosed.getError());
        assertTrue(resolveClosed.getError().contains("CERRADO"));

        ResponseDTO notFound = analyzer.dispatch(
                Lexer.parse("CERRAR_TICKET[id=999]").withSender("director@uagrm.edu.bo"));
        assertNotNull(notFound.getError());
        assertTrue(notFound.getError().contains("Ticket not found with id: 999"));

        ResponseDTO badKey = analyzer.dispatch(
                Lexer.parse("RESOLVER_TICKET[id=1, extra=2]").withSender("director@uagrm.edu.bo"));
        assertNotNull(badKey.getError());
        assertTrue(badKey.getError().contains("Unknown parameter 'extra'"));
    }

    private static final class RecordingSmtpService extends SMTPService {
        private String lastRecipient;
        private List<String> lastCcRecipients = List.of();
        private String lastTicketCode;
        private String lastTicketSubject;
        private String lastReplyRecipient;
        private List<String> lastReplyCcRecipients = List.of();
        private String lastReplyInReplyTo;
        private String lastReplyBody;
        private String lastStatusRecipient;
        private String lastStatusChanged;
        private String lastStatusInReplyTo;

        private RecordingSmtpService() {
            super(new TestMailCredentials());
        }

        @Override
        public String sendTicketThreadOpened(
                String recipientEmail,
                List<String> ccEmails,
                String ticketCode,
                String ticketSubject) {
            this.lastRecipient = recipientEmail;
            this.lastCcRecipients = ccEmails == null ? List.of() : List.copyOf(ccEmails);
            this.lastTicketCode = ticketCode;
            this.lastTicketSubject = ticketSubject;
            return "<" + ticketCode.toLowerCase() + ".test-id@mail.test>";
        }

        @Override
        public String sendTicketSupportReply(
                String recipientEmail,
                List<String> ccEmails,
                String ticketCode,
                String ticketSubject,
                String threadMessageId,
                String supportName,
                String responseBody) {
            this.lastReplyRecipient = recipientEmail;
            this.lastReplyCcRecipients = ccEmails == null ? List.of() : List.copyOf(ccEmails);
            this.lastReplyInReplyTo = threadMessageId;
            this.lastReplyBody = responseBody;
            return "<" + ticketCode.toLowerCase() + ".reply.test-id@mail.test>";
        }

        @Override
        public String sendTicketStatusChanged(
                String recipientEmail,
                String ticketCode,
                String ticketSubject,
                String threadMessageId,
                String newStatus,
                String changedByName) {
            this.lastStatusRecipient = recipientEmail;
            this.lastStatusChanged = newStatus;
            this.lastStatusInReplyTo = threadMessageId;
            return "<" + ticketCode.toLowerCase() + ".status.test-id@mail.test>";
        }
    }

    private static final class InMemoryConversationRepository extends ConversationRepository {
        private final Map<Long, Conversation> conversations = new LinkedHashMap<>();

        private InMemoryConversationRepository() {
            super(() -> null);
        }

        private Conversation addConversation(Long id, User user, Ticket ticket) {
            Conversation conversation = new Conversation();
            conversation.setId(id);
            conversation.setUser(user);
            conversation.setTicket(ticket);
            conversations.put(id, conversation);
            return conversation;
        }

        @Override
        public Optional<Conversation> findById(Long id) {
            return Optional.ofNullable(conversations.get(id));
        }

        @Override
        public Optional<Conversation> findByIdWithUserAndTicket(Long id) {
            return Optional.ofNullable(conversations.get(id));
        }

        @Override
        public Optional<Conversation> findLatestWithoutTicketByUserId(Long userId) {
            return conversations.values().stream()
                    .filter(c -> c.getUser() != null && userId.equals(c.getUser().getId()))
                    .filter(c -> c.getTicket() == null)
                    .sorted((a, b) -> b.getId().compareTo(a.getId()))
                    .findFirst();
        }
    }

    private static final class TestMailCredentials extends MailCredentials {
        @Override
        public String getMailHost() {
            return "mail.test";
        }
    }

    private static final class InMemoryTicketRepository extends TicketRepository {
        private final Map<Long, User> users = new LinkedHashMap<>();
        private final Map<Long, Priority> priorities = new LinkedHashMap<>();
        private final Map<Long, Category> categories = new LinkedHashMap<>();
        private final List<Ticket> tickets = new ArrayList<>();
        private final List<TicketMessage> messages = new ArrayList<>();
        private long sequence = 1L;
        private long messageSequence = 1L;

        private InMemoryTicketRepository() {
            super(() -> null);
            Role docenteRole = role(1L, "DOCENTE", false);
            Role directorRole = role(2L, "DIRECTOR", true);
            Role estudianteRole = role(3L, "ESTUDIANTE", false);
            Role visitanteRole = role(4L, "VISITANTE", false);
            Role tecnicoRole = role(5L, "TECNICO", true);

            Priority pAlta = priority(1L, "Alta", "ALTA");
            Priority pBaja = priority(2L, "Baja", "BAJA");
            Priority pCritica = priority(3L, "Critica", "CRITICA");
            priorities.put(1L, pAlta);
            priorities.put(2L, pBaja);
            priorities.put(3L, pCritica);

            Category cat1 = category(1L, "Acceso Moodle");
            Category cat2 = category(2L, "Examenes");
            categories.put(1L, cat1);
            categories.put(2L, cat2);

            User requesterDocente = user(1L, "Ana", "Perez", "docente@uagrm.edu.bo", docenteRole);
            User director = user(2L, "Carlos", "Rojas", "director@uagrm.edu.bo", directorRole);
            director.setPriorities(new LinkedHashSet<>(List.of(pAlta)));
            director.setCategories(new LinkedHashSet<>(List.of(cat1, cat2)));

            User requesterEstudiante = user(3L, "Luis", "Gomez", "estudiante@uagrm.edu.bo", estudianteRole);
            User requesterVisitante = user(4L, "Marta", "Dias", "visitante@gmail.com", visitanteRole);
            User technician = user(5L, "Pedro", "Tec", "pedro@uagrm.edu.bo", tecnicoRole);
            technician.setPriorities(new LinkedHashSet<>(List.of(pAlta, pBaja)));
            technician.setCategories(new LinkedHashSet<>(List.of(cat1, cat2)));

            users.put(1L, requesterDocente);
            users.put(2L, director);
            users.put(3L, requesterEstudiante);
            users.put(4L, requesterVisitante);
            users.put(5L, technician);
        }

        UserService buildUserService() {
            return new UserService(
                    new UserRepository(() -> null) {
                        @Override
                        public Optional<User> findById(Long id) {
                            return Optional.ofNullable(users.get(id));
                        }

                        @Override
                        public Optional<User> findActiveByEmailIgnoreCase(String email) {
                            return users.values().stream()
                                    .filter(u -> Boolean.TRUE.equals(u.getActive()))
                                    .filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(email))
                                    .findFirst();
                        }

                        @Override
                        public List<User> findActiveDirectorsWithCompetencies() {
                            return users.values().stream()
                                    .filter(u -> Boolean.TRUE.equals(u.getActive()))
                                    .filter(u -> u.getRole() != null && "DIRECTOR".equalsIgnoreCase(u.getRole().getName()))
                                    .toList();
                        }

                        @Override
                        public List<User> findActiveSupportUsersWithCompetencies() {
                            return users.values().stream()
                                    .filter(u -> Boolean.TRUE.equals(u.getActive()))
                                    .filter(u -> u.getRole() != null
                                            && ("DIRECTOR".equalsIgnoreCase(u.getRole().getName())
                                                    || "TECNICO".equalsIgnoreCase(u.getRole().getName())))
                                    .toList();
                        }
                    },
                    null,
                    buildCategoryService(),
                    buildPriorityService());
        }

        PriorityService buildPriorityService() {
            return new PriorityService(new PriorityRepository(() -> null) {
                @Override
                public Optional<Priority> findById(Long id) {
                    return Optional.ofNullable(priorities.get(id));
                }
            });
        }

        CategoryService buildCategoryService() {
            return new CategoryService(new CategoryRepository(() -> null) {
                @Override
                public List<Category> findByIds(List<Long> ids) {
                    List<Category> result = new ArrayList<>();
                    for (Long id : ids) {
                        if (categories.containsKey(id)) {
                            result.add(categories.get(id));
                        }
                    }
                    return result;
                }
            });
        }

        private Role role(Long id, String name, boolean internal) {
            Role role = new Role();
            role.setId(id);
            role.setName(name);
            role.setInternal(internal);
            return role;
        }

        private Priority priority(Long id, String name, String code) {
            Priority p = new Priority();
            p.setId(id);
            p.setName(name);
            p.setCode(code);
            p.setActive(Boolean.TRUE);
            return p;
        }

        private Category category(Long id, String name) {
            Category c = new Category();
            c.setId(id);
            c.setName(name);
            c.setActive(Boolean.TRUE);
            return c;
        }

        private User user(Long id, String name, String lastName, String email, Role role) {
            User u = new User();
            u.setId(id);
            u.setName(name);
            u.setLastName(lastName);
            u.setEmail(email);
            u.setRole(role);
            u.setActive(Boolean.TRUE);
            return u;
        }

        @Override
        public List<Ticket> findAllWithDetails() {
            return new ArrayList<>(tickets);
        }

        @Override
        public int findNextCorrelative() {
            int max = 0;
            for (Ticket t : tickets) {
                if (t.getCode() != null && t.getCode().startsWith("TCK-")) {
                    int n = Integer.parseInt(t.getCode().substring(4));
                    if (n > max) {
                        max = n;
                    }
                }
            }
            return max + 1;
        }

        @Override
        public Ticket create(Ticket ticket) {
            LocalDateTime now = LocalDateTime.now();
            ticket.setId(sequence++);
            ticket.setCreatedAt(now);
            ticket.setUpdatedAt(now);
            tickets.add(ticket);
            return ticket;
        }

        @Override
        public Optional<Ticket> updateEmailThread(Long ticketId, String emailThread) {
            for (Ticket t : tickets) {
                if (t.getId().equals(ticketId)) {
                    t.setEmailThread(emailThread);
                    return Optional.of(t);
                }
            }
            return Optional.empty();
        }

        @Override
        public Ticket updateLifecycleState(Ticket ticket) {
            return ticket;
        }

        @Override
        public Optional<Ticket> findByThreadOrMessageIds(List<String> messageIds) {
            for (Ticket t : tickets) {
                if (t.getEmailThread() != null && messageIds.contains(t.getEmailThread())) {
                    return Optional.of(t);
                }
            }
            for (TicketMessage m : messages) {
                if (m.getEmailMessageId() != null && messageIds.contains(m.getEmailMessageId())) {
                    return Optional.ofNullable(m.getTicket());
                }
            }
            return Optional.empty();
        }

        @Override
        public Optional<Ticket> findByCode(String code) {
            return tickets.stream()
                    .filter(t -> t.getCode() != null && t.getCode().equalsIgnoreCase(code))
                    .findFirst();
        }

        @Override
        public boolean existsMessageByEmailMessageId(String emailMessageId) {
            return messages.stream()
                    .anyMatch(m -> emailMessageId != null && emailMessageId.equals(m.getEmailMessageId()));
        }

        @Override
        public TicketMessage saveReply(Ticket ticket, TicketMessage message) {
            message.setId(messageSequence++);
            message.setCreatedAt(LocalDateTime.now());
            message.setTicket(ticket);
            messages.add(message);
            return message;
        }

        @Override
        public Optional<Ticket> findByIdWithDetails(Long id) {
            return tickets.stream()
                    .filter(t -> t.getId().equals(id))
                    .findFirst();
        }

        @Override
        public long countMessagesByTicketId(Long ticketId) {
            return messages.stream()
                    .filter(m -> m.getTicket() != null && m.getTicket().getId().equals(ticketId))
                    .count();
        }

        @Override
        public List<TicketMessage> findMessagesPageByTicketId(Long ticketId, int page, int limit) {
            return messages.stream()
                    .filter(m -> m.getTicket() != null && m.getTicket().getId().equals(ticketId))
                    .sorted((a, b) -> {
                        int cmp = b.getCreatedAt().compareTo(a.getCreatedAt());
                        return cmp != 0 ? cmp : b.getId().compareTo(a.getId());
                    })
                    .skip((long) (page - 1) * limit)
                    .limit(limit)
                    .toList();
        }
    }
}
