package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class SMTPService {

    private final SmtpSocketClient smtpSocketClient;

    public SMTPService() {
        this(new MailCredentials());
    }

    public SMTPService(MailCredentials credentials) {
        this.smtpSocketClient = new SmtpSocketClient(credentials);
    }

    public void mensaje(String email, ResponseDTO response) {
        if (response == null) {
            mensajeErrorTexto(email, "Respuesta vacia del servicio.");
            return;
        }
        if (response.getError() != null) {
            mensajeErrorTexto(email, response.getError());
            return;
        }
        if (response.hasInlineImage()) {
            mensajeConImagen(email, response, response.getInlineImageBase64(), response.getInlineImageContentId());
            return;
        }
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", renderResponse(response));
    }

    public void mensajeConImagen(String email, ResponseDTO response, String imageBase64, String contentId) {
        String html = renderPaymentResponse(response);
        smtpSocketClient.sendEmailWithInlineImage(email, "Respuesta del sistema", html, imageBase64, contentId);
    }

    public void mensajeErrorTexto(String email, String texto) {
        smtpSocketClient.sendEmail(email, "Error", renderError(texto));
    }

    public void mensajeStart(String email) {
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", renderStart());
    }

    public void mensajeHelp(String email) {
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", renderHelp());
    }

    public void mensajeComandoInvalido(String email, String commandText) {
        smtpSocketClient.sendEmail(email, "Error", renderInvalidCommand(commandText));
    }

    private String renderStart() {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;\">"
                + "<h1 style=\"color:#2c3e50;\">TecnoWeb Correo</h1>"
                + "<p>Bienvenido al sistema de comandos por correo.</p>"
                + "<p>Comandos rapidos:</p>"
                + "<ul>"
                + "<li><strong>HELP[];</strong></li>"
                + "<li><strong>LIST[usuario];</strong></li>"
                + "<li><strong>LIST[producto];</strong></li>"
                + "<li><strong>LIST[proveedor];</strong></li>"
                + "<li><strong>LIST[compra_pendiente];</strong></li>"
                + "<li><strong>LIST[auditoria];</strong></li>"
                + "<li><strong>LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];</strong></li>"
                + "<li><strong>INSERT[usuario:name=Juan Perez,email=juan@test.com,ci_nit=123];</strong></li>"
                + "<li><strong>INSERT[producto:nombre_comercial=Paracetamol,stock_actual=100];</strong></li>"
                + "<li><strong>UPDATE[producto:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];</strong></li>"
                + "<li><strong>DELETE[producto:id=1];</strong></li>"
                + "<li><strong>INSERT[compra:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=APROBADO];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=RECHAZADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];</strong></li>"
                + "</ul>"
                + "</div>";
    }

    private String renderHelp() {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;\">"
                + "<h1 style=\"color:#2c3e50;\">Ayuda de Comandos</h1>"
                + "<p>Usa los siguientes formatos en el asunto del correo:</p>"
                + "<ul>"
                + "<li><strong>START[];</strong></li>"
                + "<li><strong>HELP[];</strong></li>"
                + "<li><strong>LIST[usuario];</strong></li>"
                + "<li><strong>LIST[producto];</strong></li>"
                + "<li><strong>LIST[proveedor];</strong></li>"
                + "<li><strong>LIST[compra_pendiente];</strong></li>"
                + "<li><strong>LIST[auditoria];</strong></li>"
                + "<li><strong>LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];</strong></li>"
                + "<li><strong>INSERT[usuario:name=Juan Perez,email=juan@test.com,ci_nit=123];</strong></li>"
                + "<li><strong>UPDATE[usuario:id=1,telefono=77777777];</strong></li>"
                + "<li><strong>DELETE[usuario:id=1];</strong></li>"
                + "<li><strong>INSERT[producto:nombre_comercial=Paracetamol,stock_actual=100];</strong></li>"
                + "<li><strong>UPDATE[producto:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];</strong></li>"
                + "<li><strong>DELETE[producto:id=1];</strong></li>"
                + "<li><strong>INSERT[compra:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=APROBADO];</strong></li>"
                + "<li><strong>UPDATE[compra:id=1,estado=RECHAZADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];</strong></li>"
                + "</ul>"
                + "</div>";
    }

    private String renderInvalidCommand(String subject) {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;color:#c0392b;\">"
                + "<h2>Comando invalido</h2>"
                + "<p>No se pudo interpretar: <strong>" + escape(subject) + "</strong></p>"
                + "<p>Prueba con <strong>HELP[];</strong> para ver formatos validos.</p>"
                + "</div>";
    }

    private String renderResponse(ResponseDTO response) {
        StringBuilder html = new StringBuilder();
        html.append("<div style=\"font-family:Arial,sans-serif;padding:20px;\">")
                .append("<h2 style=\"color:#2c3e50;\">")
                .append(escape(response.getTitle()))
                .append("</h2>");

        String[][] data = response.getData();
        if (data == null || data.length == 0) {
            html.append("<p>Operacion completada.</p>");
        } else {
            html.append("<table border=\"1\" cellpadding=\"8\" cellspacing=\"0\" style=\"border-collapse:collapse;width:100%;\">");
            for (int i = 0; i < data.length; i++) {
                html.append("<tr>");
                String[] row = data[i];
                for (String col : row) {
                    if (i == 0) {
                        html.append("<th style=\"background:#f4f4f4;\">").append(escape(col)).append("</th>");
                    } else {
                        html.append("<td>").append(escape(col)).append("</td>");
                    }
                }
                html.append("</tr>");
            }
            html.append("</table>");
        }

        html.append("</div>");
        return html.toString();
    }

    private String renderPaymentResponse(ResponseDTO response) {
        String[][] data = response.getData();
        String id = getValue(data, "ID");
        String estado = getValue(data, "ESTADO");
        String producto = getValue(data, "PRODUCTO");
        String cantidad = getValue(data, "CANTIDAD");
        String total = getValue(data, "TOTAL");
        String tipoPago = getValue(data, "TIPO_PAGO");
        String transaccion = getValue(data, "TRANSACCION");

        return "<div style='margin:0;padding:0;background:#f4f7fb;font-family:Arial,Helvetica,sans-serif;color:#1f2937;'>"
                + "<div style='max-width:650px;margin:0 auto;padding:32px 16px;'>"
                + "<div style='background:#0f766e;border-radius:24px 24px 0 0;padding:26px 30px;color:#ffffff;'>"
                + "<div style='font-size:13px;letter-spacing:0.12em;text-transform:uppercase;opacity:0.86;'>SanaMed</div>"
                + "<h1 style='margin:8px 0 0;font-size:28px;line-height:1.2;font-weight:700;'>Pedido generado</h1>"
                + "<p style='margin:8px 0 0;font-size:15px;line-height:1.5;opacity:0.92;'>Escanea el codigo QR para completar el pago de tu compra.</p>"
                + "</div>"
                + "<div style='background:#ffffff;border-radius:0 0 24px 24px;padding:30px;box-shadow:0 18px 45px rgba(15,23,42,0.10);'>"
                + "<div style='text-align:center;margin-bottom:26px;'>"
                + "<div style='background:#ffffff;border:1px solid #e5e7eb;border-radius:18px;padding:18px;display:inline-block;box-shadow:0 10px 28px rgba(15,23,42,0.10);'>"
                + "<img src='cid:" + escape(response.getInlineImageContentId()) + "' alt='QR PagoFacil' style='display:block;width:290px;max-width:100%;height:auto;border-radius:10px;'/>"
                + "</div>"
                + "</div>"
                + "<div style='background:#f8fafc;border:1px solid #e2e8f0;border-radius:18px;padding:18px 20px;margin-bottom:22px;'>"
                + detailRow("Venta", id)
                + detailRow("Transaccion", transaccion)
                + detailRow("Producto", producto)
                + detailRow("Cantidad", cantidad)
                + detailRow("Tipo de pago", tipoPago)
                + detailRow("Estado", estado)
                + "<div style='display:flex;justify-content:space-between;gap:14px;'>"
                + "<span style='font-size:13px;color:#64748b;text-transform:uppercase;letter-spacing:0.08em;'>Total</span>"
                + "<strong style='font-size:18px;color:#0f172a;'>" + escape(total) + " BOB</strong>"
                + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#64748b;text-align:center;'>Este QR fue generado con PagoFacil. Si ya realizaste el pago, espera la confirmacion del sistema.</p>"
                + "</div>"
                + "</div>"
                + "</div>";
    }

    private String detailRow(String label, String value) {
        return "<div style='display:flex;justify-content:space-between;gap:14px;border-bottom:1px solid #e5e7eb;padding-bottom:12px;margin-bottom:12px;'>"
                + "<span style='font-size:13px;color:#64748b;text-transform:uppercase;letter-spacing:0.08em;'>" + escape(label) + "</span>"
                + "<strong style='font-size:15px;color:#0f172a;text-align:right;'>" + escape(value) + "</strong>"
                + "</div>";
    }

    private String getValue(String[][] data, String column) {
        if (data == null || data.length < 2 || data[0] == null || data[1] == null) {
            return "";
        }
        for (int i = 0; i < data[0].length && i < data[1].length; i++) {
            if (column.equalsIgnoreCase(data[0][i])) {
                return data[1][i];
            }
        }
        return "";
    }

    private String renderError(String error) {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;color:#c0392b;\">"
                + "<h2>Error</h2>"
                + "<p>" + escape(error) + "</p>"
                + "<p>Usa <strong>HELP[];</strong> para ver comandos validos.</p>"
                + "</div>";
    }

    private String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
