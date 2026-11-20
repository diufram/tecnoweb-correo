package com.tecnoweb.correo.shared.infra.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SmtpFifoQueueTest {

    @Test
    void queuesAllOutgoingEmailsWhenServerIsDownAndResendsInStrictFifoOrderOnRecovery() {
        ControllableSmtpSocketClient fakeClient = new ControllableSmtpSocketClient();
        fakeClient.serverOnline = false;

        SmtpFifoQueue fifoQueue = new SmtpFifoQueue(fakeClient);
        SMTPService smtpService = new SMTPService(null, fifoQueue);

        // 1. Correo de apertura de hilo de ticket
        String threadMessageId = smtpService.sendTicketThreadOpened(
                "docente@uagrm.edu.bo",
                List.of("director@uagrm.edu.bo"),
                "TCK-00001",
                "No funciona el laboratorio");
        assertNotNull(threadMessageId);
        assertTrue(threadMessageId.startsWith("<tck-00001."));

        // 2. Correo de respuesta de tabla por ejecucion del comando INSERT_TICKET
        ResponseDTO commandResponse = new ResponseDTO(
                "Ticket Created",
                new String[][] {
                        { "Codigo", "Estado" },
                        { "TCK-00001", "EN_ESPERA" }
                },
                null);
        smtpService.sendResponse("docente@uagrm.edu.bo", commandResponse);

        // 3. Correo de respuesta de soporte encadenado al mismo hilo del ticket
        String replyMessageId = smtpService.sendTicketSupportReply(
                "docente@uagrm.edu.bo",
                List.of("pedro@uagrm.edu.bo"),
                "TCK-00001",
                "No funciona el laboratorio",
                threadMessageId,
                "Carlos Rojas",
                "Ya reiniciamos el servidor del laboratorio, por favor verifica.");
        assertNotNull(replyMessageId);

        // 4. Correo de ayuda de comando general HELP[]
        smtpService.sendHelp("estudiante@uagrm.edu.bo");

        // Mientras el servidor esta caido: ningun correo salio y los 4 esperan en estricto orden FIFO
        assertTrue(fakeClient.deliveredEmails.isEmpty());
        assertEquals(4, fifoQueue.size());

        List<QueuedEmail> pendingSnapshot = fifoQueue.snapshot();
        assertEquals("TCK-00001:No funciona el laboratorio", pendingSnapshot.get(0).getSubject());
        assertEquals("Mesa de ayuda - Respuesta del sistema", pendingSnapshot.get(1).getSubject());
        assertEquals("Re: TCK-00001:No funciona el laboratorio", pendingSnapshot.get(2).getSubject());
        assertEquals("Mesa de ayuda - Ayuda de Comandos", pendingSnapshot.get(3).getSubject());

        // El worker intenta de nuevo mientras el servidor sigue caido -> el 1ro suma intentos y nadie se adelanta
        fifoQueue.processQueue();
        assertTrue(fakeClient.deliveredEmails.isEmpty());
        assertEquals(4, fifoQueue.size());
        assertTrue(fifoQueue.snapshot().get(0).getAttempts() >= 2);
        assertEquals(0, fifoQueue.snapshot().get(1).getAttempts());

        // El servidor SMTP vuelve a estar disponible -> el worker vacia toda la cola en orden FIFO (1 -> 2 -> 3 -> 4)
        fakeClient.serverOnline = true;
        fifoQueue.processQueue();

        assertTrue(fifoQueue.isEmpty());
        assertEquals(0, fifoQueue.size());
        assertEquals(4, fakeClient.deliveredEmails.size());

        QueuedEmail firstDelivered = fakeClient.deliveredEmails.get(0);
        assertEquals("docente@uagrm.edu.bo", firstDelivered.getRecipientEmail());
        assertEquals("TCK-00001:No funciona el laboratorio", firstDelivered.getSubject());
        assertEquals(threadMessageId, firstDelivered.getMessageId());

        QueuedEmail secondDelivered = fakeClient.deliveredEmails.get(1);
        assertEquals("docente@uagrm.edu.bo", secondDelivered.getRecipientEmail());
        assertEquals("Mesa de ayuda - Respuesta del sistema", secondDelivered.getSubject());

        QueuedEmail thirdDelivered = fakeClient.deliveredEmails.get(2);
        assertEquals("docente@uagrm.edu.bo", thirdDelivered.getRecipientEmail());
        assertEquals("Re: TCK-00001:No funciona el laboratorio", thirdDelivered.getSubject());
        assertEquals(replyMessageId, thirdDelivered.getMessageId());
        assertEquals(threadMessageId, thirdDelivered.getInReplyToMessageId());

        QueuedEmail fourthDelivered = fakeClient.deliveredEmails.get(3);
        assertEquals("estudiante@uagrm.edu.bo", fourthDelivered.getRecipientEmail());
        assertEquals("Mesa de ayuda - Ayuda de Comandos", fourthDelivered.getSubject());
    }

    @Test
    void permanentRecipientRejectionDoesNotBlockSubsequentQueuedEmails() {
        ControllableSmtpSocketClient fakeClient = new ControllableSmtpSocketClient();
        fakeClient.serverOnline = false;
        fakeClient.permanentlyRejectedRecipient = "noexiste@dominio.bo";

        SmtpFifoQueue fifoQueue = new SmtpFifoQueue(fakeClient);
        SMTPService smtpService = new SMTPService(null, fifoQueue);

        // Se encolan 2 correos mientras el servidor esta caido
        smtpService.sendErrorText("noexiste@dominio.bo", "Error de prueba");
        smtpService.sendHelp("valido@uagrm.edu.bo");
        assertEquals(2, fifoQueue.size());

        // Al volver el servidor, el 1ro es rechazado con 550 (error permanente) y el 2do se entrega sin bloquearse
        fakeClient.serverOnline = true;
        fifoQueue.processQueue();

        assertTrue(fifoQueue.isEmpty());
        assertEquals(1, fakeClient.deliveredEmails.size());
        assertEquals("valido@uagrm.edu.bo", fakeClient.deliveredEmails.get(0).getRecipientEmail());
        assertFalse(fakeClient.deliveredEmails.get(0).getHtmlBody().isBlank());
    }

    private static class ControllableSmtpSocketClient extends SmtpSocketClient {
        boolean serverOnline = true;
        String permanentlyRejectedRecipient;
        final List<QueuedEmail> deliveredEmails = new ArrayList<>();

        ControllableSmtpSocketClient() {
            super(null);
        }

        @Override
        public DeliveryResult deliver(QueuedEmail email) {
            if (!serverOnline) {
                return DeliveryResult.transientError("Connection timed out: mail.tecnoweb.org.bo:25");
            }
            if (permanentlyRejectedRecipient != null
                    && permanentlyRejectedRecipient.equalsIgnoreCase(email.getRecipientEmail())) {
                return DeliveryResult.permanentError("Destinatario rechazado: 550 5.1.1 User unknown");
            }
            deliveredEmails.add(email);
            return DeliveryResult.success();
        }
    }
}
