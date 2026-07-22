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

    public void mensaje(String email, ResponseDTO content) {
        if (content == null) {
            mensajeErrorTexto(email, "Respuesta vacia del servicio.");
            return;
        }
        if (content.getError() != null) {
            mensajeErrorTexto(email, content.getError());
            return;
        }
        if (content.hasInlineImage()) {
            mensajeConImagen(email, content, content.getInlineImageBase64(), content.getInlineImageContentId());
            return;
        }
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", renderResponse(content));
    }

    public void mensajeConImagen(String email, ResponseDTO content, String imageBase64, String contentId) {
        String html = renderPaymentResponse(content);
        smtpSocketClient.sendEmailWithInlineImage(email, "Respuesta del sistema", html, imageBase64, contentId);
    }

    public void mensajeErrorTexto(String email, String texto) {
        smtpSocketClient.sendEmail(email, "Error", renderError(texto));
    }

    public void mensajeNoAutorizado(String email) {
        smtpSocketClient.sendEmail(email, "Acceso denegado", renderNoAutorizado());
    }

    public void mensajeHelp(String email) {
        smtpSocketClient.sendEmail(email, "Ayuda de Comandos SanaMed", renderHelp());
    }

    public void mensajeComandoInvalido(String email, String commandText) {
        smtpSocketClient.sendEmail(email, "Comando invalido", renderInvalidCommand(commandText));
    }

    public void mensajePagoCuotaConfirmado(
            String email,
            Long cuotaId,
            Integer nroCuota,
            Double montoCuota,
            Long ventaId,
            Long planPagoId,
            String tipoPlan,
            boolean planCompletado) {
        String subject = "Confirmacion de pago - Cuota N" + nroCuota;
        String html = renderPagoCuotaConfirmado(cuotaId, nroCuota, montoCuota, ventaId, planPagoId, tipoPlan, planCompletado);
        smtpSocketClient.sendEmail(email, subject, html);
    }

    private String wrap(String title, String subtitle, String body) {
        return "<!DOCTYPE html PUBLIC '-//W3C//DTD XHTML 1.0 Transitional//EN' 'http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd'>"
                + "<html xmlns='http://www.w3.org/1999/xhtml' xmlns:v='urn:schemas-microsoft-com:vml' xmlns:o='urn:schemas-microsoft-com:office:office'>"
                + "<head><meta http-equiv='Content-Type' content='text/html; charset=UTF-8' />"
                + "<meta name='viewport' content='width=device-width, initial-scale=1.0' />"
                + "<meta name='x-apple-disable-message-reformatting' />"
                + "<title>" + escape(title) + "</title></head>"
                + "<body width='100%' style='margin:0;padding:0;background:#f4f7fb;-webkit-text-size-adjust:100%;mso-padding-alt:0;'>"
                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='background:#f4f7fb;'>"
                + "<tr>"
                + "<td align='center' valign='top' width='100%' style='padding:24px 18px;'>"
                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;max-width:1200px;margin:0 auto;background:#ffffff;border-radius:14px;box-shadow:0 10px 30px rgba(15,23,42,0.08);overflow:hidden;border:1px solid #e5e7eb;'>"
                + "<tr><td style='background:#0f766e;color:#ffffff;padding:22px 28px;'>"
                + "<h1 style='margin:0;font-family:Arial,Helvetica,sans-serif;font-size:22px;font-weight:600;line-height:1.2;'>"
                + escape(title) + "</h1>"
                + "<p style='margin:6px 0 0;font-family:Arial,Helvetica,sans-serif;font-size:14px;line-height:1.4;opacity:0.9;'>"
                + escape(subtitle) + "</p>"
                + "</td></tr>"
                + "<tr><td style='padding:24px 28px;font-family:Arial,Helvetica,sans-serif;color:#1f2937;font-size:14px;line-height:1.55;'>"
                + body
                + "</td></tr>"
                + "<tr><td style='padding:0;'>"
                + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='background:#f8fafc;border-top:1px solid #e2e8f0;border-radius:0 0 14px 14px;'>"
                + "<tr><td align='center' valign='top' style='padding:14px 28px;background:#f8fafc;color:#64748b;font-family:Arial,Helvetica,sans-serif;font-size:12px;line-height:1.4;border-radius:0 0 14px 14px;'>"
                + "TecnoWeb Correo - SanaMed Mail System"
                + "</td></tr>"
                + "</table>"
                + "</td></tr>"
                + "</table>"
                + "</td></tr></table>"
                + "</body></html>";
    }

    private String renderHelp() {
        String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:18px;'>Comandos por entidad</h2>"
                + helpSection("Generales",
                        commandItem("HELP[];", "Muestra esta ayuda."))
                + helpSection("Usuario",
                        commandItem("LIST[usuario];", "Lista clientes y proveedores. No muestra propietarios.")
                                + commandItem(
                                        "INSERT[usuario:tipo=cliente,nombre=Juan Perez,email=juan@test.com,ci_nit=123,direccion=Av Siempre Viva,telefono=77777777,nit_facturacion=123,linea_credito=1000,saldo_actual=0];",
                                        "Crea cliente. Obligatorios: tipo=cliente, nombre, email, ci_nit, direccion, telefono, nit_facturacion. Opcionales: linea_credito, saldo_actual.")
                                + commandItem(
                                        "INSERT[usuario:tipo=proveedor,nombre=Proveedor Uno,email=proveedor@test.com,ci_nit=987,direccion=Av Industrial,telefono=71111111,empresa=FarmaBol SRL];",
                                        "Crea proveedor. Obligatorios: tipo=proveedor, nombre, email, ci_nit, direccion, telefono, empresa.")
                                + commandItem(
                                        "UPDATE[usuario:id=1,nombre=Juan Perez,email=juan@test.com,ci_nit=123,direccion=Av Siempre Viva,telefono=77777777,nit_facturacion=123,linea_credito=1000,saldo_actual=0];",
                                        "Actualiza cliente o proveedor segun el id. Obligatorio: id. Campos comunes: nombre, email, ci_nit, direccion, telefono. Cliente: nit_facturacion, linea_credito, saldo_actual. Proveedor: empresa.")
                                + commandItem("DELETE[usuario:id=1];", "Desactiva cliente o proveedor. Obligatorio: id. No permite desactivar propietarios."))
                + helpSection("Producto",
                        commandItem("LIST[producto];", "Lista productos.")
                                + commandItem("INSERT[producto:nombre_comercial=Paracetamol,stock_actual=100];",
                                        "Obligatorio: nombre_comercial. Opcional: stock_actual.")
                                + commandItem(
                                        "UPDATE[producto:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];",
                                        "Obligatorio: id. Actualizables: nombre_comercial, stock_actual."))
                + helpSection("Proveedor",
                        commandItem("LIST[proveedor];",
                                "Lista proveedores. Para crear, actualizar o desactivar proveedores usa INSERT/UPDATE/DELETE[usuario] con tipo=proveedor."))
                + helpSection("Compra",
                        commandItem("LIST[compra];", "Lista general de compras a proveedores con sus detalles.")
                                + commandItem("LIST[compra:id=1];", "Detalle de una compra especifica.")
                                + commandItem(
                                "INSERT[compra:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];",
                                "Obligatorios: proveedor_id, producto_id, cantidad, precio_unitario. Opcional: observaciones.")
                                + commandItem(
                                        "UPDATE[compra:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta,proveedor_id=1];",
                                        "Contra oferta. Obligatorios: id, estado=CONTRA_OFERTA. Actualizables: cantidad, precio_unitario, observaciones. Opcional: proveedor_id.")
                                + commandItem("UPDATE[compra:id=1,estado=APROBADO,proveedor_id=1];",
                                        "Aprueba solicitud. Obligatorios: id, estado=APROBADO. Opcional: proveedor_id.")
                                + commandItem("UPDATE[compra:id=1,estado=RECHAZADO,proveedor_id=1];",
                                        "Rechaza solicitud. Obligatorios: id, estado=RECHAZADO. Opcional: proveedor_id.")
                                + commandItem("LIST[compra_pendiente];", "Lista compras pendientes de inventario."))
                + helpSection("Auditoria",
                        commandItem("LIST[auditoria];", "Lista auditoria sin filtros.")
                                + commandItem(
                                        "LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];",
                                        "Filtros opcionales: accion, desde, hasta, email_usuario. Fechas: yyyy-MM-dd o yyyy-MM-ddTHH:mm:ss."))
                + helpSection("Venta",
                        commandItem("LIST[venta];", "Lista general de sus compras realizadas con sus detalles.")
                                + commandItem("LIST[venta:id=1];", "Detalle de una venta (compra) especifica.")
                                + commandItem("INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];",
                                "Obligatorios: producto_id, cantidad, tipo_pago. tipo_pago: CONTADO o CREDITO.")
                                + commandItem("INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];",
                                        "Para CREDITO tambien es obligatorio: cuotas."))
                + helpSection("Reporte",
                        commandItem("LIST[reporte];", "Genera reporte general si no se envia tipo.")
                                + commandItem("LIST[reporte:tipo=general];",
                                        "Tipos disponibles: general, ventas, compras, inventario, usuarios, productos, mas_vendidos, stock_minimo, por_vencer, valor_inventario.")
                                + commandItem("LIST[reporte:tipo=ventas,desde=2026-01-01,hasta=2026-12-31];",
                                        "Filtros opcionales para ventas: desde, hasta.")
                                + commandItem("LIST[reporte:tipo=stock_minimo,umbral=5];",
                                        "Filtro opcional para stock_minimo: umbral. Valor por defecto: 10.")
                                + commandItem("LIST[reporte:tipo=por_vencer,dias=60];",
                                        "Filtro opcional para por_vencer: dias. Valor por defecto: 30.")
                                + commandItem("LIST[reporte:tipo=valor_inventario];",
                                        "Reporte de valor total de inventario."));

        return wrap("SanaMed - Ayuda de Comandos", "Formatos validos para enviar comandos por correo", body);
    }

    private String helpSection(String title, String items) {
        return "<p style='margin:14px 0 6px;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:14px;font-weight:600;'>"
                + escape(title) + ":</p>"
                + "<ul style='margin:0;padding-left:18px;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:13px;line-height:1.6;'>"
                + items + "</ul>";
    }

    private String commandItem(String command, String detail) {
        return "<li style='margin:0 0 8px;'>"
                + "<code style='background:#f1f5f9;padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:#0f172a;'>"
                + escape(command) + "</code>"
                + "<div style='margin:2px 0 0;color:#475569;font-size:12px;line-height:1.45;'>"
                + escape(detail) + "</div></li>";
    }

    private String renderInvalidCommand(String subject) {
        String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:18px;'>Comando no reconocido</h2>"
                + "<p style='margin:0 0 8px;font-family:Arial,Helvetica,sans-serif;color:#334155;'>No se pudo interpretar:</p>"
                + "<p style='margin:0 0 14px;'><code style='background:#f1f5f9;padding:6px 10px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:13px;color:#0f172a;display:inline-block;'>"
                + escape(subject) + "</code></p>"
                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:#334155;'>Usa <code style='background:#f1f5f9;padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:#0f172a;'>HELP[];</code> en el asunto para ver los formatos validos.</p>";
        return wrap("Comando invalido", "El comando enviado no se reconoce", body);
    }

    private String renderResponse(ResponseDTO content) {
        StringBuilder body = new StringBuilder();
        body.append("<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:18px;'>")
                .append(escape(content.getTitle())).append("</h2>");

        String[][] data = content.getData();
        if (data == null || data.length == 0) {
            body.append(
                    "<div style='background:#f8fafc;border:1px dashed #cbd5e1;padding:14px;border-radius:10px;color:#475569;font-family:Arial,Helvetica,sans-serif;font-size:13px;'>Operacion completada sin resultados.</div>");
        } else {
            body.append(
                    "<div style='width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;margin:10px 0 18px;'>"
                            + "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='width:100%;min-width:760px;border-collapse:collapse;font-family:Arial,Helvetica,sans-serif;font-size:13px;'>");
            body.append("<thead><tr>");
            String[] headers = data[0];
            for (String header : headers) {
                body.append(
                        "<th align='left' style='background:#f8fafc;padding:10px 12px;border:1px solid #e2e8f0;color:#475569;font-weight:600;white-space:nowrap;'>")
                        .append(escape(header)).append("</th>");
            }
            body.append("</tr></thead><tbody>");
            for (int i = 1; i < data.length; i++) {
                String[] row = data[i];
                body.append("<tr>");
                for (int j = 0; j < headers.length && j < row.length; j++) {
                    body.append(
                            "<td style='padding:10px 12px;border:1px solid #e2e8f0;color:#1f2937;white-space:nowrap;'>")
                            .append(escape(row[j])).append("</td>");
                }
                body.append("</tr>");
            }
            body.append("</tbody></table></div>");
        }

        return wrap("SanaMed - Resultado", "Detalle de la operacion realizada", body.toString());
    }

    private String renderPaymentResponse(ResponseDTO content) {
        String[][] data = content.getData();
        String id = getValue(data, "ID");
        String estado = getValue(data, "ESTADO");
        String producto = getValue(data, "PRODUCTO");
        String cantidad = getValue(data, "CANTIDAD");
        String total = getValue(data, "TOTAL");
        String tipoPago = getValue(data, "TIPO_PAGO");
        String transaccion = getValue(data, "TRANSACCION");

        String pillBg = "#fef3c7";
        String pillColor = "#92400e";
        if ("PAGADO".equalsIgnoreCase(estado) || "APROBADO".equalsIgnoreCase(estado)) {
            pillBg = "#dcfce7";
            pillColor = "#166534";
        } else if ("RECHAZADO".equalsIgnoreCase(estado)) {
            pillBg = "#fee2e2";
            pillColor = "#991b1b";
        }

        String body = "<div style='text-align:center;margin:6px 0 24px;'>"
                + "<div style='display:inline-block;background:#ffffff;border:1px solid #e5e7eb;border-radius:18px;padding:18px;box-shadow:0 10px 28px rgba(15,23,42,0.10);'>"
                + "<img src='cid:" + escape(content.getInlineImageContentId())
                + "' alt='QR PagoFacil' style='display:block;width:290px;max-width:100%;height:auto;border-radius:10px;'/>"
                + "</div></div>"
                + kv("Venta", id)
                + kv("Transaccion", transaccion)
                + kv("Producto", producto)
                + kv("Cantidad", cantidad)
                + kv("Tipo de pago", tipoPago)
                + kvWithPill("Estado", estado, pillBg, pillColor)
                + kv("Total", total + " BOB")
                + "<p style='margin:18px 0 0;font-family:Arial,Helvetica,sans-serif;color:#64748b;font-size:12px;line-height:1.5;text-align:center;'>Este QR fue generado con PagoFacil. Si ya realizaste el pago, espera la confirmacion del sistema.</p>";

        return wrap("SanaMed - Pedido generado", "Escanea el codigo QR para completar el pago de tu compra", body);
    }

    private String kv(String label, String value) {
        return "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='border-bottom:1px solid #e5e7eb;'>"
                + "<tr><td style='padding:10px 0;font-family:Arial,Helvetica,sans-serif;color:#64748b;font-size:12px;text-transform:uppercase;letter-spacing:0.05em;'>"
                + escape(label) + "</td>"
                + "<td align='right' style='padding:10px 0;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:14px;font-weight:600;'>"
                + escape(value) + "</td></tr></table>";
    }

    private String kvWithPill(String label, String value, String bg, String color) {
        return "<table role='presentation' border='0' cellpadding='0' cellspacing='0' width='100%' style='border-bottom:1px solid #e5e7eb;'>"
                + "<tr><td style='padding:10px 0;font-family:Arial,Helvetica,sans-serif;color:#64748b;font-size:12px;text-transform:uppercase;letter-spacing:0.05em;'>"
                + escape(label) + "</td>"
                + "<td align='right' style='padding:10px 0;'><span style='display:inline-block;padding:4px 10px;border-radius:999px;font-family:Arial,Helvetica,sans-serif;font-size:12px;font-weight:600;background:"
                + bg + ";color:" + color + ";'>" + escape(value) + "</span></td></tr></table>";
    }

    private String renderPagoCuotaConfirmado(
            Long cuotaId,
            Integer nroCuota,
            Double montoCuota,
            Long ventaId,
            Long planPagoId,
            String tipoPlan,
            boolean planCompletado) {

        String estadoPlan = planCompletado ? "COMPLETADO" : "EN PROGRESO";
        String pillBg = planCompletado ? "#dcfce7" : "#fef3c7";
        String pillColor = planCompletado ? "#166534" : "#92400e";

        String mensajePlan = planCompletado
                ? "Todas las cuotas han sido pagadas. Tu plan de pago ha sido completado."
                : "Tu cuota fue registrada. Recuerda que aun tienes cuotas pendientes en tu plan de credito.";

        String body = "<h2 style='margin:0 0 14px;font-family:Arial,Helvetica,sans-serif;color:#0f172a;font-size:18px;'>Pago recibido correctamente</h2>"
                + "<p style='margin:0 0 18px;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:14px;line-height:1.6;'>"
                + "Hemos registrado el pago de tu cuota. A continuacion el resumen:"
                + "</p>"
                + kv("Numero de cuota", "Cuota " + nroCuota)
                + kv("ID Cuota", String.valueOf(cuotaId))
                + kv("Monto pagado", montoCuota + " BOB")
                + kv("Venta", "#" + ventaId)
                + kv("Plan de pago", "#" + planPagoId + " (" + tipoPlan + ")")
                + kvWithPill("Estado del plan", estadoPlan, pillBg, pillColor)
                + "<p style='margin:20px 0 0;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:14px;line-height:1.6;background:#f0fdf4;border-left:4px solid #22c55e;padding:12px 16px;border-radius:0 8px 8px 0;'>"
                + mensajePlan
                + "</p>";

        return wrap("SanaMed - Confirmacion de Pago", "Tu cuota N" + nroCuota + " fue procesada exitosamente", body);
    }

    private String renderError(String error) {
        String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:#991b1b;font-size:18px;'>Ocurrio un problema</h2>"
                + "<p style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:14px;line-height:1.55;'>"
                + escape(error) + "</p>"
                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:14px;'>Usa <code style='background:#f1f5f9;padding:2px 6px;border-radius:6px;font-family:Consolas,Menlo,monospace;font-size:12px;color:#0f172a;'>HELP[];</code> en el asunto para ver los comandos disponibles.</p>";
        return wrap("SanaMed - Error", "No se pudo completar la operacion", body);
    }

    private String renderNoAutorizado() {
        String body = "<h2 style='margin:0 0 12px;font-family:Arial,Helvetica,sans-serif;color:#991b1b;font-size:18px;'>Acceso denegado</h2>"
                + "<p style='margin:0;font-family:Arial,Helvetica,sans-serif;color:#334155;font-size:14px;line-height:1.55;'>El remitente no esta registrado en el sistema.</p>";
        return wrap("SanaMed - Acceso denegado", "Tu correo no esta autorizado para usar este sistema", body);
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

    private String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
