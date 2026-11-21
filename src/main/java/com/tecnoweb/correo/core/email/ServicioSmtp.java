package com.tecnoweb.correo.core.email;

import java.util.Locale;
import java.util.Map;

import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Formats and sends HTML system responses, help guides, and errors via SMTP
 * using inline styles aligned with the Helpdesk Campus (theme.css) palette.
 */
public class ServicioSmtp {

        private static final String LOG_SOURCE = "SMTP";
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

        private final ClienteSmtp clienteSmtp;
        private final String mailHost;

        public ServicioSmtp() {
                this(new CredencialesCorreo());
        }

        public ServicioSmtp(CredencialesCorreo credentials) {
                this(credentials, new ClienteSmtp(credentials));
        }

        public ServicioSmtp(CredencialesCorreo credentials, ClienteSmtp clienteSmtp) {
                this.clienteSmtp = clienteSmtp != null ? clienteSmtp : new ClienteSmtp(credentials);
                String host = credentials != null ? credentials.getServidor() : null;
                this.mailHost = (host == null || host.isBlank()) ? "helpdesk.local" : host.trim();
        }

        public void enviarRespuesta(String email, RespuestaDTO contenido) {
                if (contenido == null) {
                        enviarError(email, "El servicio devolvió una respuesta vacía.");
                        return;
                }
                if (contenido.getError() != null) {
                        enviarError(email, contenido.getError());
                        return;
                }
                enviar(CorreoSaliente.estandar(
                                email,
                                SYSTEM_TITLE + " - Respuesta del sistema",
                                dibujarRespuesta(contenido)));
        }

        public void enviarError(String email, String mensajeError) {
                enviar(CorreoSaliente.estandar(
                                email,
                                SYSTEM_TITLE + " - Error",
                                dibujarError(mensajeError)));
        }

        public void enviarMensajePrueba(String email) {
                String body = "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:15px;line-height:1.6;'>Hola, estoy funcionando</p>";
                String html = envolver(
                                SYSTEM_TITLE,
                                "Prueba de conectividad SMTP",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body);
                enviar(CorreoSaliente.estandar(email, SYSTEM_TITLE + " - Prueba de correo", html));
        }

        /** Entrega el correo por SMTP en el momento; si el servidor lo rechaza o no responde, solo queda en el log. */
        private void enviar(CorreoSaliente correo) {
                ClienteSmtp.ResultadoEntrega resultado = clienteSmtp.entregar(correo);
                if (resultado.esExitoso()) {
                        Bitacora.exito(LOG_SOURCE, "enviar: correo \"" + correo.getAsunto() + "\" entregado a "
                                        + correo.getCorreoDestinatario());
                        return;
                }
                Bitacora.error(LOG_SOURCE, "enviar: no se pudo entregar el correo \"" + correo.getAsunto() + "\" a "
                                + correo.getCorreoDestinatario() + ". Detalle: " + resultado.mensajeError());
        }

        private String envolver(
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
                                + "<title>" + escapar(title) + "</title></head>"
                                + "<body width='100%' style='margin:0;padding:0;background:" + SLATE_50 + ";'>"
                                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='background:"
                                + SLATE_50 + ";'>"
                                + "<tr><td align='center' valign='top' width='100%' style='padding:24px 18px;'>"
                                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;max-width:1200px;margin:0 auto;background:#ffffff;border-radius:14px;box-shadow:0 10px 25px rgba(15,23,42,0.08);overflow:hidden;border:1px solid "
                                + SLATE_200 + ";'>"
                                + "<tr><td style='background:" + headerBg + ";border-bottom:3px solid " + headerBorder
                                + ";color:#ffffff;padding:22px 28px;'>"
                                + "<h1 style='margin:0;font-family:Arial,Helvetica,sans-serif;font-size:22px;font-weight:700;line-height:1.25;color:#ffffff;'>"
                                + escapar(title) + "</h1>"
                                + "<p style='margin:6px 0 0;font-family:Arial,Helvetica,sans-serif;font-size:13px;line-height:1.4;color:"
                                + subtitleColor + ";'>"
                                + escapar(subtitle) + "</p>"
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

        private String dibujarRespuesta(RespuestaDTO contenido) {
                StringBuilder body = new StringBuilder();
                body.append("<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:")
                                .append(SLATE_900)
                                .append(";font-size:18px;'>")
                                .append(escapar(contenido.getTitulo()))
                                .append("</h2>");

                if (contenido.getCamposResumen() != null && !contenido.getCamposResumen().isEmpty()) {
                        body.append(dibujarTarjetaResumen(contenido.getCamposResumen()));
                }

                if (contenido.getSubtituloSeccion() != null && !contenido.getSubtituloSeccion().isBlank()) {
                        body.append("<p style='margin:16px 0 8px;font-family:Arial,Helvetica,sans-serif;color:")
                                        .append(SLATE_700)
                                        .append(";font-size:13px;font-weight:600;'>")
                                        .append(escapar(contenido.getSubtituloSeccion()))
                                        .append("</p>");
                }

                String[][] data = contenido.getDatos();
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
                                                .append(escapar(header))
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
                                                        .append(formatearCeldaTabla(headers[j], row[j]))
                                                        .append("</td>");
                                }
                                body.append("</tr>");
                        }
                        body.append("</tbody></table></div>");
                }

                return envolver(
                                SYSTEM_TITLE + " - Resultado",
                                "Detalle de la consulta o modificacion",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                body.toString());
        }

        private String dibujarTarjetaResumen(Map<String, String> summaryFields) {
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
                                        .append(escapar(entry.getKey()))
                                        .append("</td>")
                                        .append("<td style='padding:9px 12px;border-bottom:1px solid ")
                                        .append(SLATE_200)
                                        .append(";color:")
                                        .append(SLATE_900)
                                        .append(";vertical-align:top;'>")
                                        .append(formatearCeldaTabla(entry.getKey(), entry.getValue()))
                                        .append("</td></tr>");
                        index++;
                }
                card.append("</table></div>");
                return card.toString();
        }

        private String formatearCeldaTabla(String header, String value) {
                String safe = escapar(value);
                if (header == null || value == null) {
                        return safe;
                }
                String normalizedHeader = header.trim().toLowerCase(Locale.ROOT);
                String normalizedValue = value.trim().toUpperCase(Locale.ROOT);

                if ("active".equals(normalizedHeader) || "activo".equals(normalizedHeader)
                                || "internal".equals(normalizedHeader) || "es_interno".equals(normalizedHeader)
                                || "session".equals(normalizedHeader) || "sesion".equals(normalizedHeader)) {
                        if ("TRUE".equals(normalizedValue)) {
                                return insignia(safe, SUCCESS_100, SUCCESS_800);
                        }
                        if ("FALSE".equals(normalizedValue)) {
                                return insignia(safe, SLATE_200, SLATE_600);
                        }
                }

                if ("code".equals(normalizedHeader) || "codigo".equals(normalizedHeader)) {
                        return switch (normalizedValue) {
                                case "CRITICA" -> insignia(safe, DANGER_800, "#ffffff");
                                case "ALTA" -> insignia(safe, DANGER_100, DANGER_700);
                                case "MEDIA" -> insignia(safe, WARNING_100, WARNING_800);
                                case "BAJA" -> insignia(safe, SUCCESS_100, SUCCESS_800);
                                default -> safe;
                        };
                }

                if ("estado".equals(normalizedHeader) || "status".equals(normalizedHeader)) {
                        return switch (normalizedValue) {
                                case "EN_ESPERA" -> insignia(safe, WARNING_100, WARNING_800);
                                case "ESPERANDO_POR_CLIENTE" -> insignia(safe, PRIMARY_100, PRIMARY_700);
                                case "CLIENTE_ESPERANDO_RESPUESTA" -> insignia(safe, DANGER_100, DANGER_700);
                                case "RESUELTO" -> insignia(safe, SUCCESS_100, SUCCESS_800);
                                case "CERRADO" -> insignia(safe, SLATE_200, SLATE_600);
                                default -> safe;
                        };
                }

                return safe;
        }

        private String insignia(String text, String bgColor, String textColor) {
                return "<span style='display:inline-block;padding:3px 9px;border-radius:999px;font-size:11px;font-weight:700;background:"
                                + bgColor + ";color:" + textColor + ";'>" + text + "</span>";
        }

        private String dibujarError(String error) {
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + DANGER_800
                                + ";font-size:18px;'>Ocurrio un problema</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + DANGER_50
                                + ";border:1px solid " + DANGER_200 + ";border-radius:8px;color:" + DANGER_800
                                + ";font-size:14px;line-height:1.55;'>"
                                + escapar(error) + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;'>Envia <code style='background:" + SLATE_100 + ";border:1px solid "
                                + SLATE_300
                                + ";padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>AYUDA[*]</code> en el asunto para ver los comandos disponibles.</p>";
                return envolver(
                                SYSTEM_TITLE + " - Error",
                                "No se pudo completar la operacion",
                                DANGER_600,
                                DANGER_700,
                                DANGER_100,
                                body);
        }

        private String escapar(String text) {
                if (text == null) {
                        return "";
                }
                return text.replace("&", "&amp;")
                                .replace("<", "&lt;")
                                .replace(">", "&gt;")
                                .replace("\"", "&quot;");
        }
}
