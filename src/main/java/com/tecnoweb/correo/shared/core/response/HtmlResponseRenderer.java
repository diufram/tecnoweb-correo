package com.tecnoweb.correo.shared.core.response;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class HtmlResponseRenderer {

    public String renderStart() {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;\">"
                + "<h1 style=\"color:#2c3e50;\">TecnoWeb Correo</h1>"
                + "<p>Bienvenido al sistema de comandos por correo.</p>"
                + "<p>Comandos rapidos:</p>"
                + "<ul>"
                + "<li><strong>HELP[];</strong></li>"
                + "<li><strong>LIST[usuarios];</strong></li>"
                + "<li><strong>LIST[productos];</strong></li>"
                + "<li><strong>LIST[proveedores];</strong></li>"
                + "<li><strong>LIST[compras_pendientes];</strong></li>"
                + "<li><strong>LIST[auditoria];</strong></li>"
                + "<li><strong>LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];</strong></li>"
                + "<li><strong>INSERT[usuarios:nombres=Juan,apellidos=Perez,email=juan@test.com,nit=123];</strong></li>"
                + "<li><strong>INSERT[productos:nombre_comercial=Paracetamol,stock_actual=100];</strong></li>"
                + "<li><strong>UPDATE[productos:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];</strong></li>"
                + "<li><strong>DELETE[productos:id=1];</strong></li>"
                + "<li><strong>INSERT[compras:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=APROBADO];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=RECHAZADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];</strong></li>"
                + "</ul>"
                + "</div>";
    }

    public String renderHelp() {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;\">"
                + "<h1 style=\"color:#2c3e50;\">Ayuda de Comandos</h1>"
                + "<p>Usa los siguientes formatos en el asunto del correo:</p>"
                + "<ul>"
                + "<li><strong>START[];</strong></li>"
                + "<li><strong>HELP[];</strong></li>"
                + "<li><strong>LIST[usuarios];</strong></li>"
                + "<li><strong>LIST[productos];</strong></li>"
                + "<li><strong>LIST[proveedores];</strong></li>"
                + "<li><strong>LIST[compras_pendientes];</strong></li>"
                + "<li><strong>LIST[auditoria];</strong></li>"
                + "<li><strong>LIST[auditoria:accion=CREAR_USUARIO,desde=2026-01-01,hasta=2026-12-31,email_usuario=juan@test.com];</strong></li>"
                + "<li><strong>INSERT[usuarios:nombres=Juan,apellidos=Perez,email=juan@test.com,nit=123];</strong></li>"
                + "<li><strong>UPDATE[usuarios:id=1,telefono=77777777];</strong></li>"
                + "<li><strong>DELETE[usuarios:id=1];</strong></li>"
                + "<li><strong>INSERT[productos:nombre_comercial=Paracetamol,stock_actual=100];</strong></li>"
                + "<li><strong>UPDATE[productos:id=1,nombre_comercial=Paracetamol 500mg,stock_actual=120];</strong></li>"
                + "<li><strong>DELETE[productos:id=1];</strong></li>"
                + "<li><strong>INSERT[compras:proveedor_id=1,producto_id=1,cantidad=10,precio_unitario=25.5,observaciones=Compra urgente];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=CONTRA_OFERTA,cantidad=12,precio_unitario=24.5,observaciones=Contra oferta];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=APROBADO];</strong></li>"
                + "<li><strong>UPDATE[compras:id=1,estado=RECHAZADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CONTADO];</strong></li>"
                + "<li><strong>INSERT[venta:producto_id=1,cantidad=2,tipo_pago=CREDITO,cuotas=3];</strong></li>"
                + "</ul>"
                + "</div>";
    }

    public String renderInvalidCommand(String subject) {
        return "<div style=\"font-family:Arial,sans-serif;padding:20px;color:#c0392b;\">"
                + "<h2>Comando invalido</h2>"
                + "<p>No se pudo interpretar: <strong>" + escape(subject) + "</strong></p>"
                + "<p>Prueba con <strong>HELP[];</strong> para ver formatos validos.</p>"
                + "</div>";
    }

    public String renderResponse(ResponseDTO response) {
        if (response == null) {
            return renderError("Respuesta vacia del servicio.");
        }
        if (response.getError() != null) {
            return renderError(response.getError());
        }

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

    public String renderError(String error) {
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
