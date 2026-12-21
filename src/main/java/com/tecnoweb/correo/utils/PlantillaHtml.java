package com.tecnoweb.correo.utils;

import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.errores.CodigoError;
import java.util.Locale;

public class PlantillaHtml {
        public static final String TITULO_SISTEMA = "Mesa de ayuda";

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
        private static final String WARNING_100 = "#fef3c7";
        private static final String WARNING_800 = "#92400e";

        private static final String DANGER_50 = "#fef2f2";
        private static final String DANGER_100 = "#fee2e2";
        private static final String DANGER_200 = "#fecaca";
        private static final String DANGER_600 = "#dc2626";
        private static final String DANGER_700 = "#b91c1c";
        private static final String DANGER_800 = "#991b1b";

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
                                + TITULO_SISTEMA + " - Sistema de Tickets por Correo"
                                + "</td></tr></table>"
                                + "</td></tr></table>"
                                + "</td></tr></table>"
                                + "</body></html>";
        }

        public String renderizar(Respuesta respuesta) {
                String cuerpo = dibujar(respuesta);
                return envolver(
                                TITULO_SISTEMA + " - Resultado",
                                "Detalle de la consulta o modificación",
                                PRIMARY_600,
                                PRIMARY_700,
                                PRIMARY_100,
                                cuerpo);
        }

        private String dibujar(Respuesta respuesta) {
                if (respuesta instanceof Respuesta.Tabla tabla) {
                        return dibujarTabla(tabla.titulo(), aMatriz(tabla));
                }
                if (respuesta instanceof Respuesta.Detalle detalle) {
                        return dibujarDetalle(detalle);
                }
                if (respuesta instanceof Respuesta.Compuesta compuesta) {
                        StringBuilder cuerpo = new StringBuilder();
                        compuesta.partes().forEach(parte -> cuerpo.append(dibujar(parte)));
                        return cuerpo.toString();
                }
                return dibujarMensaje((Respuesta.Mensaje) respuesta);
        }

        private String[][] aMatriz(Respuesta.Tabla tabla) {
                if (tabla.filas().isEmpty()) {
                        return new String[0][];
                }
                String[][] matriz = new String[tabla.filas().size() + 1][];
                matriz[0] = tabla.encabezados().toArray(new String[0]);
                for (int i = 0; i < tabla.filas().size(); i++) {
                        matriz[i + 1] = tabla.filas().get(i).toArray(new String[0]);
                }
                return matriz;
        }

        private String dibujarDetalle(Respuesta.Detalle detalle) {
                StringBuilder body = new StringBuilder();
                body.append(titulo(detalle.titulo()));
                body.append("<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;border-collapse:collapse;font-family:Arial,Helvetica,sans-serif;font-size:13px;margin:10px 0 18px;'>");
                detalle.campos().forEach((campo, valor) -> body
                                .append("<tr><td style='width:30%;padding:10px 12px;border:1px solid ")
                                .append(SLATE_200)
                                .append(";background:")
                                .append(SLATE_100)
                                .append(";color:")
                                .append(SLATE_700)
                                .append(";font-weight:700;'>")
                                .append(escapar(campo))
                                .append("</td><td style='padding:10px 12px;border:1px solid ")
                                .append(SLATE_200)
                                .append(";color:")
                                .append(SLATE_900)
                                .append(";'>")
                                .append(formatearCeldaTabla(campo, valor))
                                .append("</td></tr>"));
                body.append("</table>");
                return body.toString();
        }

        private String dibujarMensaje(Respuesta.Mensaje mensaje) {
                return titulo(mensaje.titulo())
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;line-height:1.6;white-space:pre-wrap;'>" + escapar(mensaje.subtitulo()) + "</p>";
        }

        private String titulo(String texto) {
                return "<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_900
                                + ";font-size:18px;'>" + escapar(texto) + "</h2>";
        }

        private String dibujarTabla(String titulo, String[][] data) {
                StringBuilder body = new StringBuilder();
                body.append("<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:")
                                .append(SLATE_900)
                                .append(";font-size:18px;'>")
                                .append(escapar(titulo))
                                .append("</h2>");

                if (data == null || data.length == 0) {
                        body.append("<div style='background:")
                                        .append(SLATE_50)
                                        .append(";border:1px dashed ")
                                        .append(SLATE_300)
                                        .append(";padding:14px;border-radius:10px;color:")
                                        .append(SLATE_600)
                                        .append(";font-family:Arial,Helvetica,sans-serif;font-size:13px;'>Operación completada sin resultados.</div>");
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

                return body.toString();
        }

        private String formatearCeldaTabla(String header, String value) {
                String safe = escapar(value);
                if (header == null || value == null) {
                        return safe;
                }
                String normalizedHeader = header.trim().toLowerCase(Locale.ROOT);
                String normalizedValue = value.trim().toUpperCase(Locale.ROOT);

                if ("active".equals(normalizedHeader) || "activo".equals(normalizedHeader)) {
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

        public String asuntoDe(Respuesta respuesta) {
                return TITULO_SISTEMA + " - " + respuesta.titulo();
        }

        public String asuntoDeError() {
                return TITULO_SISTEMA + " - Error";
        }

        public String asuntoDeError(CodigoError codigo) {
                return codigo == null ? asuntoDeError() : TITULO_SISTEMA + " - Error " + codigo.name();
        }

        public String renderizarError(String error) {
                return renderizarError(error, null);
        }

        public String renderizarError(String error, CodigoError codigo) {
                String detalle = codigo == null ? escapar(error)
                                : "<strong>" + codigo.name() + "</strong> · " + escapar(error);
                String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:" + DANGER_800
                                + ";font-size:18px;'>Ocurrió un problema</h2>"
                                + "<div style='margin:0 0 14px;padding:12px 14px;background:" + DANGER_50
                                + ";border:1px solid " + DANGER_200 + ";border-radius:8px;color:" + DANGER_800
                                + ";font-size:14px;line-height:1.55;'>"
                                + detalle + "</div>"
                                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:" + SLATE_700
                                + ";font-size:14px;'>Envía <code style='background:" + SLATE_100 + ";border:1px solid "
                                + SLATE_300
                                + ";padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:"
                                + PRIMARY_700 + ";'>HELP[]</code> en el asunto para ver los comandos disponibles.</p>";
                return envolver(
                                TITULO_SISTEMA + " - Error",
                                "No se pudo completar la operación",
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
