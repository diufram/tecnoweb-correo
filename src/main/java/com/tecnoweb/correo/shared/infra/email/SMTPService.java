package com.tecnoweb.correo.shared.infra.email;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

/**
 * Formats and sends HTML system responses, help guides, and errors via SMTP
 * using inline styles aligned with the Helpdesk Campus (theme.css) palette.
 */
public class SMTPService {

        private static final String SYSTEM_TITLE = "Mesa de ayuda";

        private static final String PRIMARY_100 = "#e0f2fe";
        private static final String PRIMARY_600 = "#0284c7";
        private static final String PRIMARY_700 = "#0369a1";

        private static final String SLATE_50 = "#f8fafc";
        private static final String SLATE_100 = "#f1f5f9";
        private static final String SLATE_200 = "#e2e8f0";
        private static final String SLATE_300 = "#cbd5e1";
        private static final String SLATE_500 = "#64748b";
        private static final String SLATE_600 = "#475569";
        private static final String SLATE_700 = "#334155";
        private static final String SLATE_900 = "#0f172a";

        private static final String SUCCESS_100 = "#d1fae5";
        private static final String SUCCESS_800 = "#065f46";

        private static final String WARNING_50 = "#fffbeb";
        private static final String WARNING_100 = "#fef3c7";
        private static final String WARNING_200 = "#fde68a";
        private static final String WARNING_600 = "#d97706";
        private static final String WARNING_700 = "#b45309";
        private static final String WARNING_800 = "#92400e";

        private static final String DANGER_50 = "#fef2f2";
        private static final String DANGER_100 = "#fee2e2";
        private static final String DANGER_200 = "#fecaca";
        private static final String DANGER_600 = "#dc2626";
        private static final String DANGER_700 = "#b91c1c";
        private static final String DANGER_800 = "#991b1b";

        private final SmtpFifoQueue smtpFifoQueue;
        private final String mailHost;

        public SMTPService() {
                this(new MailCredentials(), SmtpFifoQueue.getInstance());
        }

        public SMTPService(MailCredentials credentials) {
                this(credentials, new SmtpFifoQueue(new SmtpSocketClient(credentials)));
        }

        public SMTPService(MailCredentials credentials, SmtpFifoQueue smtpFifoQueue) {
                this.smtpFifoQueue = smtpFifoQueue != null
                                ? smtpFifoQueue
                                : new SmtpFifoQueue(new SmtpSocketClient(credentials));
                String host = credentials != null ? credentials.getMailHost() : null;
                this.mailHost = (host == null || host.isBlank()) ? "helpdesk.local" : host.trim();
        }

        public SmtpFifoQueue getMailQueue() {
                return smtpFifoQueue;
        }

        public void sendResponse(String email, ResponseDTO content) {
                if (content == null) {
                        sendErrorText(email, "Empty response returned by service.");
                        return;
                }
                if (content.getError() != null) {
                        sendErrorText(email, content.getError());
                        return;
                }
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                email,
                                SYSTEM_TITLE + " - Respuesta del sistema",
                                renderResponse(content)));
        }

        public void sendErrorText(String email, String errorMessage) {
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                email,
                                SYSTEM_TITLE + " - Error",
                                renderError(errorMessage)));
        }

        public void sendUnauthorized(String email) {
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                email,
                                SYSTEM_TITLE + " - Acceso denegado",
                                renderUnauthorized()));
        }

        public void sendHelp(String email) {
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                email,
                                SYSTEM_TITLE + " - Ayuda de Comandos",
                                renderHelp()));
        }

        public void sendInvalidCommand(String email, String rawSubject, String detail) {
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                email,
                                SYSTEM_TITLE + " - Comando invalido",
                                renderInvalidCommand(rawSubject, detail)));
        }

        /**
         * Enqueues the initial thread-opening email to the ticket requester in the FIFO
         * queue and returns
         * the generated RFC 5322 {@code Message-ID}.
         */
        public String sendTicketThreadOpened(String recipientEmail, String ticketCode, String ticketSubject) {
                return sendTicketThreadOpened(recipientEmail, List.of(), ticketCode, ticketSubject);
        }

        /**
         * Enqueues the initial thread-opening email to the ticket requester (To) and
         * observing
         * technical/director users (Cc) sharing a single RFC 5322 {@code Message-ID}.
         */
        public String sendTicketThreadOpened(
                        String recipientEmail,
                        List<String> ccEmails,
                        String ticketCode,
                        String ticketSubject) {
                String safeCode = ticketCode == null ? "TCK" : ticketCode.trim().toLowerCase(Locale.ROOT);
                String messageId = "<" + safeCode + "." + UUID.randomUUID() + "@" + mailHost + ">";
                String emailSubject = ticketCode + ":" + ticketSubject;

                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Se inicio la incidencia: " + escape(ticketSubject) + "</h2>"
                                + "<p style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;line-height:1.55;'>Su solicitud ha sido registrada correctamente y se ha abierto este hilo de correo para dar seguimiento al caso.</p>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + SLATE_50
                                + ";border:1px solid " + SLATE_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:"
                                + SLATE_700 + ";'>"
                                + "<strong>Codigo de ticket:</strong> " + escape(ticketCode) + "<br/>"
                                + "<strong>Estado actual:</strong> EN_ESPERA"
                                + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_600
                                + ";font-size:13px;'>Puede responder directamente a este correo para mantener la comunicacion en el mismo hilo.</p>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Apertura de ticket " + ticketCode,
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);

                smtpFifoQueue.enqueue(
                                QueuedEmail.withMessageId(recipientEmail, ccEmails, emailSubject, html, messageId));
                return messageId;
        }

        /**
         * Enqueues a support reply chained to an existing ticket email thread (using
         * {@code In-Reply-To} and {@code References}) and returns the newly generated
         * RFC 5322 {@code Message-ID}.
         */
        public String sendTicketSupportReply(
                        String recipientEmail,
                        List<String> ccEmails,
                        String ticketCode,
                        String ticketSubject,
                        String threadMessageId,
                        String supportName,
                        String responseBody) {
                String safeCode = ticketCode == null ? "TCK" : ticketCode.trim().toLowerCase(Locale.ROOT);
                String messageId = "<" + safeCode + ".reply." + UUID.randomUUID() + "@" + mailHost + ">";
                String emailSubject = "Re: " + ticketCode + ":" + ticketSubject;
                String safeSupportName = (supportName == null || supportName.isBlank()) ? "Equipo de Soporte"
                                : supportName.trim();

                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Respuesta de soporte - " + escape(ticketCode) + "</h2>"
                                + "<div style='margin:0 0 14px;padding:14px 16px;background:" + SLATE_50
                                + ";border:1px solid " + SLATE_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:14px;color:"
                                + SLATE_900
                                + ";line-height:1.6;white-space:pre-line;'>"
                                + escape(responseBody)
                                + "</div>"
                                + "<p style='margin:0 0 8px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:13px;'><strong>Respondido por:</strong> " + escape(safeSupportName)
                                + " &nbsp;|&nbsp; <strong>Estado actual:</strong> ESPERANDO_POR_CLIENTE</p>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_600
                                + ";font-size:13px;'>Puede responder directamente a este correo para continuar en el mismo hilo.</p>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Seguimiento de ticket " + ticketCode,
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);

                smtpFifoQueue.enqueue(QueuedEmail.inThread(
                                recipientEmail, ccEmails, emailSubject, html, messageId, threadMessageId));
                return messageId;
        }

        /**
         * Notifies the requester in the existing ticket thread when an internal user
         * transitions the ticket to {@code RESUELTO} or {@code CERRADO}.
         */
        public String sendTicketStatusChanged(
                        String recipientEmail,
                        String ticketCode,
                        String ticketSubject,
                        String threadMessageId,
                        String newStatus,
                        String changedByName) {
                String safeCode = ticketCode == null ? "TCK" : ticketCode.trim().toLowerCase(Locale.ROOT);
                String normalizedStatus = newStatus == null ? "" : newStatus.trim().toUpperCase(Locale.ROOT);
                String messageId = "<" + safeCode + ".status." + UUID.randomUUID() + "@" + mailHost + ">";
                String emailSubject = "Re: " + ticketCode + ":" + ticketSubject;
                String safeActor = (changedByName == null || changedByName.isBlank()) ? "Equipo de Soporte"
                                : changedByName.trim();

                boolean isClosed = "CERRADO".equals(normalizedStatus);
                String detailText = isClosed
                                ? "Su ticket ha sido cerrado definitivamente y ya no admite nuevas respuestas. "
                                                + "Si el problema persiste o necesita mas ayuda, por favor abra un nuevo ticket enviando "
                                                + "INSERT_TICKET[asunto=&quot;...&quot;, descripcion=&quot;...&quot;, categoria=[1], prioridad=1] en el asunto."
                                : "Su ticket ha sido marcado como resuelto. Si el problema persiste, puede responder directamente a este correo para reabrirlo.";

                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Actualizacion de estado - " + escape(ticketCode) + "</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + SLATE_50
                                + ";border:1px solid " + SLATE_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:"
                                + SLATE_700 + ";'>"
                                + "<strong>Nuevo estado:</strong> " + escape(normalizedStatus) + "<br/>"
                                + "<strong>Actualizado por:</strong> " + escape(safeActor)
                                + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;line-height:1.55;'>" + detailText + "</p>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Estado actualizado en ticket " + ticketCode,
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);

                smtpFifoQueue.enqueue(QueuedEmail.inThread(
                                recipientEmail, List.of(), emailSubject, html, messageId, threadMessageId));
                return messageId;
        }

        /**
         * Notifies an active {@code DIRECTOR} when a {@code TECNICO} submits a
         * reassignment request.
         */
        public void sendReassignmentRequested(
                        String directorEmail,
                        Long assignmentId,
                        String ticketCode,
                        String ticketSubject,
                        String requesterName,
                        String proposedTechName,
                        String reason) {
                String idLabel = assignmentId == null ? "?" : String.valueOf(assignmentId);
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Solicitud de reasignacion #" + escape(idLabel) + " - "
                                + escape(ticketCode) + "</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + SLATE_50
                                + ";border:1px solid " + SLATE_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:"
                                + SLATE_700 + ";'>"
                                + "<strong>Ticket:</strong> " + escape(ticketCode) + " - " + escape(ticketSubject)
                                + "<br/>"
                                + "<strong>Solicitante:</strong> " + escape(requesterName) + "<br/>"
                                + "<strong>Tecnico propuesto:</strong> " + escape(proposedTechName) + "<br/>"
                                + "<strong>Motivo:</strong> " + escape(reason)
                                + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:13px;'>Para aprobar o rechazar, envia en el asunto: "
                                + "<code style='background:" + SLATE_100 + ";border:1px solid " + SLATE_300
                                + ";padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>"
                                + "RESOLVER_REASIGNACION[id=" + escape(idLabel)
                                + ", aprobada=true, motivo=\"...\"]</code></p>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Solicitud de reasignacion pendiente en " + ticketCode,
                                WARNING_600,
                                WARNING_700,
                                WARNING_100,
                                body);
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                directorEmail,
                                SYSTEM_TITLE + " - Solicitud de reasignacion " + ticketCode,
                                html));
        }

        /**
         * Notifies the newly assigned technician (or previous technician) when a ticket
         * is assigned/reassigned.
         */
        public void sendTicketAssigned(
                        String recipientEmail,
                        String ticketCode,
                        String ticketSubject,
                        String assignedTechName,
                        String directorName,
                        String reason,
                        boolean isNewAssignee) {
                String heading = isNewAssignee
                                ? "Se te ha asignado el ticket " + ticketCode
                                : "El ticket " + ticketCode + " ha sido reasignado";
                String intro = isNewAssignee
                                ? "Direccion te ha designado como responsable del siguiente ticket:"
                                : "Direccion ha transferido el siguiente ticket a otro tecnico:";

                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>" + escape(heading) + "</h2>"
                                + "<p style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;'>" + escape(intro) + "</p>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + SLATE_50
                                + ";border:1px solid " + SLATE_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:"
                                + SLATE_700 + ";'>"
                                + "<strong>Ticket:</strong> " + escape(ticketCode) + " - " + escape(ticketSubject)
                                + "<br/>"
                                + "<strong>Tecnico asignado:</strong> " + escape(assignedTechName) + "<br/>"
                                + "<strong>Autorizado por:</strong> " + escape(directorName) + "<br/>"
                                + "<strong>Motivo / Observacion:</strong> " + escape(reason)
                                + "</div>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Actualizacion de asignacion - " + ticketCode,
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                recipientEmail,
                                SYSTEM_TITLE + " - Asignacion de ticket " + ticketCode,
                                html));
        }

        /**
         * Notifies the requesting technician when a {@code DIRECTOR} rejects their
         * reassignment request.
         */
        public void sendReassignmentRejected(
                        String requesterEmail,
                        Long assignmentId,
                        String ticketCode,
                        String ticketSubject,
                        String directorName,
                        String reason) {
                String idLabel = assignmentId == null ? "?" : String.valueOf(assignmentId);
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Solicitud de reasignacion #" + escape(idLabel) + " rechazada</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + DANGER_50
                                + ";border:1px solid " + DANGER_200
                                + ";border-radius:8px;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:"
                                + DANGER_800 + ";'>"
                                + "<strong>Ticket:</strong> " + escape(ticketCode) + " - " + escape(ticketSubject)
                                + "<br/>"
                                + "<strong>Revisado por:</strong> " + escape(directorName) + "<br/>"
                                + "<strong>Motivo de resolucion:</strong> " + escape(reason)
                                + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:13px;'>El ticket permanece bajo tu responsabilidad actual.</p>";

                String html = wrap(
                                SYSTEM_TITLE,
                                "Solicitud rechazada - " + ticketCode,
                                DANGER_600,
                                DANGER_700,
                                DANGER_100,
                                body);
                smtpFifoQueue.enqueue(QueuedEmail.standard(
                                requesterEmail,
                                SYSTEM_TITLE + " - Reasignacion rechazada " + ticketCode,
                                html));
        }

        public void sendTestMessage(String email) {
                String body = "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:15px;line-height:1.6;'>Hola, estoy funcionando</p>";
                String html = wrap(
                                SYSTEM_TITLE,
                                "Prueba de conectividad SMTP",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);
                smtpFifoQueue.enqueue(QueuedEmail.standard(email, SYSTEM_TITLE + " - Prueba de correo", html));
        }

        private String wrap(
                        String title,
                        String subtitle,
                        String headerBg,
                        String headerBorder,
                        String subtitleColor,
                        String body) {
                return "<!DOCTYPE html PUBLIC '-//W3C//DTD XHTML 1.0 Transitional//EN' 'http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd'>"
                                + "<html xmlns='http://www.w3.org/1999/xhtml'>"
                                + "<head><meta http-equiv='Content-Type' content='text/html; charset=UTF-8' />"
                                + "<meta name='viewport' content='width=device-width, initial-scale=1.0' />"
                                + "<title>" + escape(title) + "</title></head>"
                                + "<body width='100%' style='margin:0;padding:0;background:" + SLATE_50 + ";'>"
                                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='background:"
                                + SLATE_50 + ";'>"
                                + "<tr><td align='center' valign='top' width='100%' style='padding:24px 18px;'>"
                                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;max-width:1200px;margin:0 auto;background:#ffffff;border-radius:14px;box-shadow:0 10px 25px rgba(15,23,42,0.08);overflow:hidden;border:1px solid "
                                + SLATE_200 + ";'>"
                                + "<tr><td style='background:" + headerBg + ";border-bottom:3px solid " + headerBorder
                                + ";color:#ffffff;padding:22px 28px;'>"
                                + "<h1 style='margin:0;font-family:Arial,Helvetica,sans-serif;font-size:22px;font-weight:700;line-height:1.25;color:#ffffff;'>"
                                + escape(title) + "</h1>"
                                + "<p style='margin:6px 0 0;font-family:Arial,Helvetica,sans-serif;font-size:13px;line-height:1.4;color:"
                                + subtitleColor + ";'>"
                                + escape(subtitle) + "</p>"
                                + "</td></tr>"
                                + "<tr><td style='padding:24px 28px;font-family:Arial,Helvetica,sans-serif;color:"
                                + SLATE_700 + ";font-size:14px;line-height:1.55;background:#ffffff;'>"
                                + body
                                + "</td></tr>"
                                + "<tr><td style='padding:0;'>"
                                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='background:"
                                + SLATE_100 + ";border-top:1px solid " + SLATE_200 + ";'>"
                                + "<tr><td align='center' valign='top' style='padding:14px 28px;background:" + SLATE_100
                                + ";color:" + SLATE_500
                                + ";font-family:Arial,Helvetica,sans-serif;font-size:12px;line-height:1.4;'>"
                                + SYSTEM_TITLE + " - Sistema de Tickets por Correo"
                                + "</td></tr></table>"
                                + "</td></tr></table>"
                                + "</td></tr></table>"
                                + "</body></html>";
        }

        private String renderHelp() {
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Comandos disponibles (enviar en el Asunto / Subject)</h2>"
                                + "<p style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_600
                                + ";font-size:13px;'>"
                                + "Tipos de datos: <strong>string</strong> entre comillas (\"...\"), <strong>int</strong> sin comillas (1, 20), <strong>boolean</strong> sin comillas (true/false) y arreglos ([1,2,3] o [\"a\",\"b\"]).</p>"
                                + helpSection("General (disponible para cualquier correo)",
                                                commandItem("HELP[]",
                                                                "Muestra esta guia de comandos. No requiere estar registrado."))
                                + helpSection("Bot de ayuda: como empezar",
                                                commandItem(
                                                                "BOT_PREGUNTAR[nueva=true, texto=\"Hola tengo problemas para iniciar sesion\"]",
                                                                "1) Cuentale tu problema al bot. nueva: boolean (true inicia una conversacion), texto: string (<= 255).")
                                                                + commandItem(
                                                                                "BOT_PREGUNTAR[nueva=false, texto=\"No recuerdo mi clave\"]",
                                                                                "2) Si el bot te pide mas detalle, responde con nueva=false para seguir la misma conversacion.")
                                                                + commandItem(
                                                                                "BOT_RESUELTO[]",
                                                                                "3) Si el bot resolvio tu problema, marca tu ultima conversacion como resuelta.")
                                                                +
                                                                commandItem(
                                                                                "LIST_CONVERSACION[]",
                                                                                "Bandeja de conversaciones con el bot. Los roles internos ven todas; el resto solo las suyas. Filtros opcionales: [resuelto=true|false], [ticket=true|false].")
                                                                + commandItem(
                                                                                "AUDITAR_BOT[]",
                                                                                "Resumen de resoluciones del bot (total, resueltas por el bot, escaladas a ticket, abiertas y tasa de resolucion). Solo roles internos."))
                                + helpSection("FAQ - preguntas frecuentes del bot (solo roles internos)",
                                                commandItem("LIST_FAQ[]",
                                                                "Lista las FAQ activas. Filtros opcionales: [activo=true], [activo=false] o [todos=true].")
                                                                + commandItem("SHOW_FAQ[id=1]",
                                                                                "Muestra una FAQ por su ID (int > 0).")
                                                                + commandItem(
                                                                                "INSERT_FAQ[pregunta=\"Olvide mi contrasena\", respuesta=\"Pulsa 'Olvide mi contrasena' en la plataforma.\"]",
                                                                                "Crea una FAQ. Parametros: pregunta: string (<= 255, unica), respuesta: string (<= 255).")
                                                                + commandItem(
                                                                                "UPDATE_FAQ[id=1, pregunta=\"Olvide mi contrasena\", respuesta=\"Nueva respuesta\", activo=true]",
                                                                                "Actualiza una FAQ. Parametros: id: int, pregunta: string, respuesta: string, activo?: boolean.")
                                                                + commandItem("DELETE_FAQ[id=1]",
                                                                                "Desactiva logicamente una FAQ (activo = false); el bot deja de usarla."))
                                + helpSection("Tickets (ticket)",
                                                commandItem("LIST_TICKET[]",
                                                                "Lista los tickets registrados con su codigo, solicitante, tecnico, prioridad, categorias, asunto, estado y fechas.")
                                                                + commandItem(
                                                                                "SHOW_TICKET[id=1, page=1, limit=10]",
                                                                                "Muestra el detalle completo de un ticket y sus mensajes paginados (mas recientes primero). Parametros: id: int, page?: int (defecto 1), limit?: int (defecto 10, max 50).")
                                                                + commandItem(
                                                                                "INSERT_TICKET[asunto=\"Error al subir examen\", descripcion=\"Al adjuntar el PDF aparece error 500\", categoria=[1,2], prioridad=1]",
                                                                                "Abre un ticket para el remitente (debe tener rol con es_interno=false), asigna al primer DIRECTOR o TECNICO competente y abre el hilo compartido. Parametros: asunto: string (<= 200), descripcion: string (<= 1000), categoria: int[], prioridad: int, conversacion?: int (opcional).")
                                                                + commandItem(
                                                                                "TICKET_RESPONSE[id=1, response=\"Ya revisamos el laboratorio, por favor verifica el acceso.\"]",
                                                                                "Responde un ticket como soporte (DIRECTOR o TECNICO asignado), actualiza estado a ESPERANDO_POR_CLIENTE, registra el mensaje y envia la respuesta en el hilo del solicitante. Parametros: id: int, response: string (<= 2000).")
                                                                + commandItem(
                                                                                "RESOLVER_TICKET[id=1]",
                                                                                "Marca un ticket como RESUELTO y registra fecha_resuelto (solo usuarios con rol es_interno=true). Parametros: id: int.")
                                                                + commandItem(
                                                                                "CERRAR_TICKET[id=1]",
                                                                                "Cierra definitivamente un ticket (estado CERRADO) y registra fecha_cierre (solo usuarios con rol es_interno=true). Parametros: id: int."))
                                + helpSection("Asignaciones y reasignaciones de tickets (asignacion)",
                                                commandItem(
                                                                "SOLICITAR_REASIGNACION[ticket=1, tecnico=3, motivo=\"Requiere especialista en redes\"]",
                                                                "Solo TECNICO asignado al ticket. Registra una solicitud PENDIENTE proponiendo otro tecnico y notifica a Direccion. Parametros: ticket: int, tecnico: int, motivo: string (<= 1000).")
                                                                + commandItem(
                                                                                "ASIGNAR_TICKET[ticket=1, tecnico=3, motivo=\"Redistribucion de carga\"]",
                                                                                "Solo DIRECTOR. Asigna o reasigna directamente un ticket (estado APROBADA, tipo_origen ASIGNACION_DIRECTA). Parametros: ticket: int, tecnico: int, motivo?: string (<= 1000).")
                                                                + commandItem(
                                                                                "RESOLVER_REASIGNACION[id=5, aprobada=true, motivo=\"Aprobado por especialidad\"]",
                                                                                "Solo DIRECTOR. Aprueba (aprobada=true, reasigna al tecnico propuesto) o rechaza (aprobada=false) una solicitud pendiente. Parametros: id: int, aprobada: boolean, motivo?: string (<= 1000).")
                                                                + commandItem(
                                                                                "LIST_ASIGNACION[]",
                                                                                "Solo roles internos (DIRECTOR ve todas; TECNICO ve donde participa). Filtros opcionales: [estado=\"PENDIENTE\"|\"APROBADA\"|\"RECHAZADA\"], [ticket=1]."))
                                + helpSection("Notificaciones (notificaciones)",
                                                commandItem(
                                                                "LIST_NOTIFICACION[page=1, limit=10]",
                                                                "Lista las notificaciones registradas ordenadas por fecha de creacion descendente (mas recientes primero) con los datos parseados en espanol. Parametros opcionales: page?: int (defecto 1), limit?: int (defecto 10, max 10)."))
                                + helpSection("Indicadores de rendimiento: FRT y MTTR (solo roles internos)",
                                                commandItem(
                                                                "METRICAS_FRT[]",
                                                                "FRT (tiempo de primera respuesta): promedio, mediana, minimo, maximo y tickets sin respuesta. Filtros opcionales: [desde=\"2026-01-01\", hasta=\"2026-01-31\"] (fecha de creacion del ticket, formato yyyy-MM-dd).")
                                                                + commandItem(
                                                                                "METRICAS_MTTR[desde=\"2026-01-01\"]",
                                                                                "MTTR (tiempo medio de resolucion): promedio, mediana, minimo, maximo y tickets sin resolver. Mismos filtros opcionales desde/hasta."))
                                + helpSection("Reportes y estadisticas (solo roles internos)",
                                                commandItem(
                                                                "REPORTE_TICKETS[agrupar=\"prioridad\", desde=\"2026-01-01\", hasta=\"2026-01-31\"]",
                                                                "Estadistica de tickets: cantidad, resueltos y porcentaje por grupo. agrupar?: \"estado\" (defecto), \"prioridad\", \"categoria\" o \"tecnico\"; desde?/hasta?: string yyyy-MM-dd."))
                                + helpSection("Roles (rol)",
                                                commandItem("LIST_ROLES[]",
                                                                "Lista los roles del sistema. Filtro opcional: [es_interno=true] o [es_interno=false]."))
                                + helpSection("Usuarios (usuario)",
                                                commandItem("LIST_USUARIO[]",
                                                                "Lista usuarios activos. Filtros opcionales: [activo=true], [activo=false] o [todos=true].")
                                                                + commandItem("SHOW_USUARIO[id=1]",
                                                                                "Muestra un usuario por su ID (int > 0).")
                                                                + commandItem(
                                                                                "INSERT_USUARIO[nombre=\"Carlos\", apellido=\"Rojas\", correo=\"carlos@uagrm.edu.bo\", sesion=true, rol=\"TECNICO\", moodle_user_id=101, categoria=[1,2], prioridad=[1,2]]",
                                                                                "Crea un usuario. Obligatorios: nombre: string, apellido: string, correo: string, sesion: boolean, rol: string (nombre del rol). Opcionales: moodle_user_id?: int, categoria?: int[], prioridad?: int[].")
                                                                + commandItem(
                                                                                "UPDATE_USUARIO[id=1, nombre=\"Carlos\", apellido=\"Rojas\", correo=\"carlos@uagrm.edu.bo\", sesion=false, rol=\"TECNICO\", categoria=[1], prioridad=[1,2], activo=true]",
                                                                                "Actualiza un usuario y sus relaciones en usuario_categoria y usuario_prioridad.")
                                                                + commandItem("DELETE_USUARIO[id=1]",
                                                                                "Desactiva logicamente un usuario (activo = false)."))
                                + helpSection("Categorias (categoria)",
                                                commandItem("LIST_CATEGORIA[]",
                                                                "Lista categorias activas. Filtros opcionales: [activo=true], [activo=false] o [todos=true].")
                                                                + commandItem("SHOW_CATEGORIA[id=1]",
                                                                                "Muestra una categoria por su ID (int > 0).")
                                                                + commandItem(
                                                                                "INSERT_CATEGORIA[nombre=\"Subir examenes\", descripcion=\"Problemas para subir examenes\"]",
                                                                                "Crea una categoria. Parametros: nombre: string (<= 100 chars, obligatorio), descripcion?: string (opcional).")
                                                                + commandItem(
                                                                                "UPDATE_CATEGORIA[id=1, nombre=\"Acceso Moodle\", descripcion=\"Problemas de matricula\", activo=true]",
                                                                                "Actualiza categoria. Parametros: id: int, nombre: string, descripcion?: string, activo?: boolean.")
                                                                + commandItem("DELETE_CATEGORIA[id=1]",
                                                                                "Desactiva logicamente una categoria (activo = false)."))
                                + helpSection("Prioridades (prioridad)",
                                                commandItem("LIST_PRIORIDAD[]",
                                                                "Lista prioridades activas. Filtros opcionales: [activo=true], [activo=false] o [todos=true].")
                                                                + commandItem("SHOW_PRIORIDAD[id=1]",
                                                                                "Muestra una prioridad por su ID (int > 0).")
                                                                + commandItem(
                                                                                "INSERT_PRIORIDAD[nombre=\"Baja\", codigo=\"LOW\", peso=1, horas=20]",
                                                                                "Crea prioridad. Parametros: nombre: string (<= 50), codigo: string (<= 20, unico), peso: int (> 0), horas: int (> 0).")
                                                                + commandItem(
                                                                                "UPDATE_PRIORIDAD[id=1, nombre=\"Alta Urgencia\", codigo=\"ALTA\", peso=2, horas=4, activo=true]",
                                                                                "Actualiza prioridad. Parametros: id: int, nombre: string, codigo: string, peso: int, horas: int, activo?: boolean.")
                                                                + commandItem("DELETE_PRIORIDAD[id=1]",
                                                                                "Desactiva logicamente una prioridad (activo = false)."));

                return wrap(
                                SYSTEM_TITLE + " - Ayuda de Comandos",
                                "Formato esperado: COMANDO[clave1=valor1, clave2=valor2, ...]",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);
        }

        private String helpSection(String title, String items) {
                return "<p style='margin:16px 0 8px;font-family:Arial,Helvetica,sans-serif;color:" + PRIMARY_700
                                + ";font-size:14px;font-weight:700;'>"
                                + escape(title) + ":</p>"
                                + "<ul style='margin:0;padding-left:18px;font-family:Arial,Helvetica,sans-serif;color:"
                                + SLATE_700 + ";font-size:13px;line-height:1.6;'>"
                                + items + "</ul>";
        }

        private String commandItem(String command, String detail) {
                return "<li style='margin:0 0 10px;'>"
                                + "<code style='background:" + SLATE_100 + ";border:1px solid " + SLATE_300
                                + ";padding:3px 7px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>"
                                + escape(command) + "</code>"
                                + "<div style='margin:3px 0 0;color:" + SLATE_600
                                + ";font-size:12px;line-height:1.45;'>"
                                + escape(detail) + "</div></li>";
        }

        private String renderInvalidCommand(String rawSubject, String detail) {
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>Comando no reconocido o sintaxis invalida</h2>"
                                + "<p style='margin:0 0 8px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";'>Asunto recibido:</p>"
                                + "<p style='margin:0 0 14px;'><code style='background:" + SLATE_100
                                + ";border:1px solid " + SLATE_300
                                + ";padding:6px 10px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:13px;color:"
                                + SLATE_900 + ";display:inline-block;'>"
                                + escape(rawSubject) + "</code></p>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + WARNING_50
                                + ";border:1px solid " + WARNING_200 + ";border-radius:8px;color:" + WARNING_800
                                + ";font-size:13px;'>"
                                + "<strong>Detalle:</strong> " + escape(detail) + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";'>Envia <code style='background:" + SLATE_100 + ";border:1px solid " + SLATE_300
                                + ";padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>HELP[]</code> en el asunto para ver los formatos validos.</p>";
                return wrap(
                                SYSTEM_TITLE + " - Comando Invalido",
                                "No se pudo interpretar el comando del asunto",
                                WARNING_600,
                                WARNING_700,
                                WARNING_100,
                                body);
        }

        private String renderResponse(ResponseDTO content) {
                StringBuilder body = new StringBuilder();
                body.append("<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:")
                                .append(SLATE_900)
                                .append(";font-size:18px;'>")
                                .append(escape(content.getTitle()))
                                .append("</h2>");

                if (content.getSummaryFields() != null && !content.getSummaryFields().isEmpty()) {
                        body.append(renderSummaryCard(content.getSummaryFields()));
                }

                if (content.getSectionSubtitle() != null && !content.getSectionSubtitle().isBlank()) {
                        body.append("<p style='margin:16px 0 8px;font-family:Arial,Helvetica,sans-serif;color:")
                                        .append(SLATE_700)
                                        .append(";font-size:13px;font-weight:600;'>")
                                        .append(escape(content.getSectionSubtitle()))
                                        .append("</p>");
                }

                String[][] data = content.getData();
                if (data == null || data.length == 0) {
                        body.append("<div style='background:")
                                        .append(SLATE_50)
                                        .append(";border:1px dashed ")
                                        .append(SLATE_300)
                                        .append(";padding:14px;border-radius:10px;color:")
                                        .append(SLATE_600)
                                        .append(";font-family:Arial,Helvetica,sans-serif;font-size:13px;'>Operacion completada sin resultados.</div>");
                } else {
                        body.append("<div style='width:100%;overflow-x:auto;margin:10px 0 18px;'>"
                                        + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;min-width:700px;border-collapse:collapse;font-family:Arial,Helvetica,sans-serif;font-size:13px;'>");
                        body.append("<thead><tr>");
                        String[] headers = data[0];
                        for (String header : headers) {
                                body.append("<th align='left' style='background:")
                                                .append(SLATE_100)
                                                .append(";padding:10px 12px;border:1px solid ")
                                                .append(SLATE_200)
                                                .append(";color:")
                                                .append(SLATE_700)
                                                .append(";font-weight:700;white-space:nowrap;'>")
                                                .append(escape(header))
                                                .append("</th>");
                        }
                        body.append("</tr></thead><tbody>");
                        for (int i = 1; i < data.length; i++) {
                                String[] row = data[i];
                                String rowBg = (i % 2 == 0) ? SLATE_50 : "#ffffff";
                                body.append("<tr style='background:").append(rowBg).append(";'>");
                                for (int j = 0; j < headers.length && j < row.length; j++) {
                                        body.append("<td style='padding:10px 12px;border:1px solid ")
                                                        .append(SLATE_200)
                                                        .append(";color:")
                                                        .append(SLATE_900)
                                                        .append(";'>")
                                                        .append(formatTableCell(headers[j], row[j]))
                                                        .append("</td>");
                                }
                                body.append("</tr>");
                        }
                        body.append("</tbody></table></div>");
                }

                return wrap(
                                SYSTEM_TITLE + " - Resultado",
                                "Detalle de la consulta o modificacion",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body.toString());
        }

        private String renderSummaryCard(Map<String, String> summaryFields) {
                StringBuilder card = new StringBuilder();
                card.append("<div style='margin:0 0 18px;border:1px solid ")
                                .append(SLATE_200)
                                .append(";border-radius:10px;overflow:hidden;'>")
                                .append("<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;border-collapse:collapse;font-family:Arial,Helvetica,sans-serif;font-size:13px;'>");
                int index = 0;
                for (Map.Entry<String, String> entry : summaryFields.entrySet()) {
                        String rowBg = (index % 2 == 0) ? SLATE_50 : "#ffffff";
                        card.append("<tr style='background:").append(rowBg).append(";'>")
                                        .append("<td width='190' style='width:190px;padding:9px 12px;border-bottom:1px solid ")
                                        .append(SLATE_200)
                                        .append(";color:")
                                        .append(SLATE_700)
                                        .append(";font-weight:700;vertical-align:top;'>")
                                        .append(escape(entry.getKey()))
                                        .append("</td>")
                                        .append("<td style='padding:9px 12px;border-bottom:1px solid ")
                                        .append(SLATE_200)
                                        .append(";color:")
                                        .append(SLATE_900)
                                        .append(";vertical-align:top;'>")
                                        .append(formatTableCell(entry.getKey(), entry.getValue()))
                                        .append("</td></tr>");
                        index++;
                }
                card.append("</table></div>");
                return card.toString();
        }

        private String formatTableCell(String header, String value) {
                String safe = escape(value);
                if (header == null || value == null) {
                        return safe;
                }
                String normalizedHeader = header.trim().toLowerCase(Locale.ROOT);
                String normalizedValue = value.trim().toUpperCase(Locale.ROOT);

                if ("active".equals(normalizedHeader) || "activo".equals(normalizedHeader)
                                || "internal".equals(normalizedHeader) || "es_interno".equals(normalizedHeader)
                                || "session".equals(normalizedHeader) || "sesion".equals(normalizedHeader)) {
                        if ("TRUE".equals(normalizedValue)) {
                                return badge(safe, SUCCESS_100, SUCCESS_800);
                        }
                        if ("FALSE".equals(normalizedValue)) {
                                return badge(safe, SLATE_200, SLATE_600);
                        }
                }

                if ("code".equals(normalizedHeader) || "codigo".equals(normalizedHeader)) {
                        return switch (normalizedValue) {
                                case "CRITICA" -> badge(safe, DANGER_800, "#ffffff");
                                case "ALTA" -> badge(safe, DANGER_100, DANGER_700);
                                case "MEDIA" -> badge(safe, WARNING_100, WARNING_800);
                                case "BAJA" -> badge(safe, SUCCESS_100, SUCCESS_800);
                                default -> safe;
                        };
                }

                if ("estado".equals(normalizedHeader) || "status".equals(normalizedHeader)) {
                        return switch (normalizedValue) {
                                case "EN_ESPERA" -> badge(safe, WARNING_100, WARNING_800);
                                case "ESPERANDO_POR_CLIENTE" -> badge(safe, PRIMARY_100, PRIMARY_700);
                                case "CLIENTE_ESPERANDO_RESPUESTA" -> badge(safe, DANGER_100, DANGER_700);
                                case "RESUELTO" -> badge(safe, SUCCESS_100, SUCCESS_800);
                                case "CERRADO" -> badge(safe, SLATE_200, SLATE_600);
                                default -> safe;
                        };
                }

                return safe;
        }

        private String badge(String text, String bgColor, String textColor) {
                return "<span style='display:inline-block;padding:3px 9px;border-radius:999px;font-size:11px;font-weight:700;background:"
                                + bgColor + ";color:" + textColor + ";'>" + text + "</span>";
        }

        private String renderError(String error) {
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + DANGER_800
                                + ";font-size:18px;'>Ocurrio un problema</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + DANGER_50
                                + ";border:1px solid " + DANGER_200 + ";border-radius:8px;color:" + DANGER_800
                                + ";font-size:14px;line-height:1.55;'>"
                                + escape(error) + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;'>Envia <code style='background:" + SLATE_100 + ";border:1px solid "
                                + SLATE_300
                                + ";padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>HELP[]</code> en el asunto para ver los comandos disponibles.</p>";
                return wrap(
                                SYSTEM_TITLE + " - Error",
                                "No se pudo completar la operacion",
                                DANGER_600,
                                DANGER_700,
                                DANGER_100,
                                body);
        }

        private String renderUnauthorized() {
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + DANGER_800
                                + ";font-size:18px;'>Acceso denegado</h2>"
                                + "<div style='padding:12px 14px;background:" + DANGER_50 + ";border:1px solid "
                                + DANGER_200 + ";border-radius:8px;color:" + DANGER_800
                                + ";font-size:14px;line-height:1.55;'>"
                                + "El remitente no esta registrado o no se encuentra activo en el sistema.<br/>"
                                + "Puedes enviar <strong>HELP[]</strong> en el Asunto para ver la guia de comandos.</div>";
                return wrap(
                                SYSTEM_TITLE + " - Acceso Denegado",
                                "Correo no autorizado",
                                DANGER_600,
                                DANGER_700,
                                DANGER_100,
                                body);
        }

        private String escape(String text) {
                if (text == null) {
                        return "";
                }
                return text.replace("&", "&amp;")
                                .replace("<", "&lt;")
                                .replace(">", "&gt;")
                                .replace("\"", "&quot;");
        }
}
