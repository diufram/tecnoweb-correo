/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.handler;

import com.tecnoweb.correo.client.ClientSMTP;
import com.tecnoweb.correo.dato.CommandDTO;
import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.dato.MessageDTO;
import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.help.Lexer;
import com.tecnoweb.correo.modules.clientes.ClienteService;
import com.tecnoweb.correo.presentacion.FichaPresentation;
import com.tecnoweb.correo.presentacion.UserPresentation;
import com.tecnoweb.correo.service.AvanceService;
import com.tecnoweb.correo.service.DepositoService;
import com.tecnoweb.correo.service.PagoService;
import com.tecnoweb.correo.service.PresupuestoService;
import com.tecnoweb.correo.service.ReservaService;
import com.tecnoweb.correo.service.ReservaServicioService;
import com.tecnoweb.correo.service.RoleService;
import com.tecnoweb.correo.service.ServicioService;
import com.tecnoweb.correo.service.TicketService;
import com.tecnoweb.correo.service.UserService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

/**
 *
 * @author USER
 */
public class HanddlerMessage {

    private MessageDTO mensajeEmisor;
    private CredentialDTO credencial;
    private ResponseDTO response;
    private ClientSMTP clientSMTP;
    private UserService userService;
    private RoleService roleService;
    private ClienteService clienteService;
    private ServicioService servicioService;
    private ReservaService reservaService;
    private TicketService ticketService;
    private AvanceService avanceService;
    private DepositoService depositoService;
    private PagoService pagoService;
    private PresupuestoService presupuestoService;
    private ReservaServicioService reservaServicioService;

    public HanddlerMessage(
            CredentialDTO credencial,
            MessageDTO mensajeEmisor) {
        this.mensajeEmisor = mensajeEmisor;
        this.credencial = credencial;
        this.clientSMTP = new ClientSMTP(credencial);
        this.userService = new UserService();
        this.roleService = new RoleService();
        this.clienteService = new ClienteService();
        this.servicioService = new ServicioService();
        this.reservaService = new ReservaService();
        this.ticketService = new TicketService();
        this.avanceService = new AvanceService();
        this.depositoService = new DepositoService();
        this.pagoService = new PagoService();
        this.presupuestoService = new PresupuestoService();
        this.reservaServicioService = new ReservaServicioService();
    }

    public String startHTML() {
        return "<div style=\"font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f4f4; padding: 30px;\">\n"
                + "  <div style=\"text-align: center; margin-bottom: 30px;\">\n"
                + "    <h1 style=\"color: #333333; text-transform: uppercase; letter-spacing: 2px; margin: 0;\">Servicios de Maestranza Certero SRL</h1>\n"
                + "    <p style=\"color: #777777; font-size: 16px; margin-top: 10px;\">Soluciones precisas para proyectos industriales y de construcción</p>\n"
                + "  </div>\n"
                + "\n"
                + "  <div style=\"display: flex; flex-wrap: wrap; justify-content: center; text-align: center;\">\n"
                + "    <table role=\"presentation\" cellspacing=\"10\" cellpadding=\"0\" border=\"0\" style=\"margin: auto;\">\n"
                + "      <tr>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[roles];&body=LIST[roles];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Roles</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[users];&body=LIST[users];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Usuarios</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[servicios];&body=LIST[servicios];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Servicios</a></td>\n"
                + "      </tr>\n"
                + "      <tr>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[presupuestos];&body=LIST[presupuestos];\" "
                + "               style=\"background-color: #f39c12; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Presupuestos</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[clientes];&body=LIST[clientes];\" "
                + "               style=\"background-color: #f39c12; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Clientes</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[reservas];&body=LIST[reservas];\" "
                + "               style=\"background-color: #f39c12; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Reservas</a></td>\n"
                + "      </tr>\n"
                + "      <tr>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[reserva_servicios];&body=LIST[reserva_servicios];\" "
                + "               style=\"background-color: #d35400; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Reserva-Servicio</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[depositos];&body=LIST[depositos];\" "
                + "               style=\"background-color: #d35400; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Depósitos</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[avances];&body=LIST[avances];\" "
                + "               style=\"background-color: #d35400; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Avances</a></td>\n"
                + "      </tr>\n"
                + "      <tr>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[tickets];&body=LIST[tickets];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Tickets</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=LIST[pagos];&body=LIST[pagos];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Gestionar Pagos</a></td>\n"
                + "        <td><a href=\"mailto:grupo10sc@tecnoweb.org.bo?subject=ESTADISTICAS[];&body=ESTADISTICAS[];\" "
                + "               style=\"background-color: #e67e22; color: #ffffff; padding: 18px 36px; border-radius: 8px; text-decoration: none; display: inline-block; font-size: 18px; font-weight: bold;\">Reportes y Estadísticas</a></td>\n"
                + "      </tr>\n"
                + "    </table>\n"
                + "  </div>\n"
                + "</div>";
    }
    public String errorHTML(String error) {
        return "<style>\n"
                + "    .container-title {\n"
                + "        display:flex;\n"
                + "        justify-content: center;\n"
                + "        align-content: center;\n"
                + "        color: red;\n"
                + "    }\n"
                + "    .error {\n"
                + "        width: 100%;\n"
                + "        margin:10px;\n"
                + "        padding: 20px;\n"
                + "        border: 1px solid red;\n"
                + "        color: red;\n"
                + "        font-weight: bold;\n"
                + "        text-align: center;\n"
                + "        margin-top: 20px;\n"
                + "    }\n"
                + "    .container-subtitle {\n"
                + "        margin: 10px;\n"
                + "        font-weight: 400px;\n"
                + "        color: red;\n"
                + "    }\n"
                + "</style>\n"
                + "<div class=\"container-title\">\n"
                + "    <h1>Error</h1>\n"
                + "</div>\n"
                + "<div class=\"error\">\n"
                + "    " + error + "\n"
                + "</div>\n"
                + "<p class=\"container-subtitle\">Puede ver la ayuda de los comandos colocando <strong>HELP[];</strong> o puede iniciar con las opciones usando el comando <strong>START[];</strong></p>\n"
                + "";
    }
    public String helpHTML() {
        return "<div style=\"font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f4f4; padding: 30px;\">\n"
                + "  <div style=\"text-align: center; margin-bottom: 30px;\">\n"
                + "    <h1 style=\"color: #333333; text-transform: uppercase; letter-spacing: 2px; margin: 0;\">Comandos de ayuda - Servicios de Maestranza Certero SRL</h1>\n"
                + "    <p style=\"color: #777777; font-size: 16px; margin-top: 10px;\">Guía de comandos para la gestión de los diferentes módulos del sistema</p>\n"
                + "  </div>\n"
                + "\n"
                + "  <table role=\"presentation\" cellpadding=\"10\" cellspacing=\"0\" border=\"0\" style=\"width: 100%; border-collapse: collapse; background-color: #ffffff;\">\n"
                + "    <thead>\n"
                + "      <tr style=\"background-color: #e67e22; color: #ffffff; text-align: left;\">\n"
                + "        <th style=\"padding: 12px; width: 200px; font-size: 18px;\">Módulo</th>\n"
                + "        <th style=\"padding: 12px; font-size: 18px;\">Comandos disponibles</th>\n"
                + "      </tr>\n"
                + "    </thead>\n"
                + "    <tbody>\n"
                + createHelpRow("Gestionar Usuario",
                        "LIST[users];",
                        "LIST[users:id,ci,nombres,apellidos,email,password,estado,rol_id];",
                        "INSERT[users:ci,nombres,apellidos,email,password,estado,rol_id];",
                        "UPDATE[users:id=number,ci,nombres,apellidos,email,password,estado,rol_id];",
                        "SHOW[users:id=number];",
                        "DELETE[users:id=number];")
                + createHelpRow("Gestionar Roles",
                        "LIST[roles];",
                        "LIST[roles:id,nombre,descripcion];",
                        "INSERT[roles:nombre,descripcion];",
                        "UPDATE[roles:id=number,nombre,descripcion];",
                        "SHOW[roles:id=number];",
                        "DELETE[roles:id=number];")
                + createHelpRow("Gestionar Clientes",
                        "LIST[clientes];",
                        "LIST[clientes:id,nombres,apellidos,email,nit];",
                        "INSERT[clientes:nombres,apellidos,email,nit];",
                        "UPDATE[clientes:id=number,nombres,apellidos,email,nit];",
                        "SHOW[clientes:id=number];",
                        "DELETE[clientes:id=number];")
                + createHelpRow("Gestionar Servicios",
                        "LIST[servicios];",
                        "LIST[servicios:id,nombre,detalles,precio];",
                        "INSERT[servicios:nombre,detalles,precio];",
                        "UPDATE[servicios:id=number,nombre,detalles,precio];",
                        "SHOW[servicios:id=number];",
                        "DELETE[servicios:id=number];")
                + createHelpRow("Gestionar Reservas",
                        "LIST[reservas];",
                        "LIST[reservas:id,fecha,hora,estado,cliente_id];",
                        "INSERT[reservas:fecha,hora,estado,cliente_id];",
                        "UPDATE[reservas:id=number,fecha,hora,estado,cliente_id];",
                        "SHOW[reservas:id=number];",
                        "DELETE[reservas:id=number];")
                + createHelpRow("Gestionar Tickets",
                        "LIST[tickets];",
                        "LIST[tickets:id,detalles,nro,reserva_id];",
                        "INSERT[tickets:detalles,nro,reserva_id];",
                        "UPDATE[tickets:id=number,detalles,nro,reserva_id];",
                        "SHOW[tickets:id=number];",
                        "DELETE[tickets:id=number];")
                + createHelpRow("Gestionar Avances",
                        "LIST[avances];",
                        "LIST[avances:id,notas,estado,foto,reserva_id];",
                        "INSERT[avances:notas,estado,foto,reserva_id];",
                        "UPDATE[avances:id=number,notas,estado,foto,reserva_id];",
                        "SHOW[avances:id=number];",
                        "DELETE[avances:id=number];")
                + createHelpRow("Gestionar Depósitos",
                        "LIST[depositos];",
                        "LIST[depositos:id,comprobante,monto,saldo,reserva_id];",
                        "INSERT[depositos:comprobante,monto,saldo,reserva_id];",
                        "UPDATE[depositos:id=number,comprobante,monto,saldo,reserva_id];",
                        "SHOW[depositos:id=number];",
                        "DELETE[depositos:id=number];")
                + createHelpRow("Gestionar Pagos",
                        "LIST[pagos];",
                        "LIST[pagos:id,fecha,comprobante,monto,saldo,total,reserva_id];",
                        "INSERT[pagos:fecha,comprobante,monto,saldo,total,reserva_id];",
                        "UPDATE[pagos:id=number,fecha,comprobante,monto,saldo,total,reserva_id];",
                        "SHOW[pagos:id=number];",
                        "DELETE[pagos:id=number];")
                + createHelpRow("Gestionar Reserva-Servicios",
                        "LIST[reserva_servicios];",
                        "LIST[reserva_servicios:id,reserva_id,servicio_id];",
                        "INSERT[reserva_servicios:reserva_id,servicio_id];",
                        "UPDATE[reserva_servicios:id=number,reserva_id,servicio_id];",
                        "SHOW[reserva_servicios:id=number];",
                        "DELETE[reserva_servicios:id=number];")
                + createHelpRow("Gestionar Presupuestos",
                        "LIST[presupuestos];",
                        "LIST[presupuestos:id,detalles,monto,servicio_id,reserva_id];",
                        "INSERT[presupuestos:detalles,monto,servicio_id,reserva_id];",
                        "UPDATE[presupuestos:id=number,detalles,monto,servicio_id,reserva_id];",
                        "SHOW[presupuestos:id=number];",
                        "DELETE[presupuestos:id=number];")
                + "    </tbody>\n"
                + "  </table>\n"
                + "</div>";
    }

    /**
     * Método auxiliar para crear filas del HTML (puede ubicarse dentro de la
     * misma clase)
     */
    private String createHelpRow(String title, String... commands) {
        StringBuilder sb = new StringBuilder();
        sb.append("<tr style='border-bottom: 1px solid #ddd;'>");
        sb.append("<td style='vertical-align: top; padding: 10px; color: #333333; font-weight: bold;'>").append(title).append("</td>");
        sb.append("<td style='padding: 10px;'>");
        for (String cmd : commands) {
            sb.append("<p style='margin: 4px 0; color: #555555; font-family: monospace;'>").append(cmd).append("</p>");
        }
        sb.append("</td></tr>");
        return sb.toString();
    }

    public String listarHTML(String title, String[][] dato, String list, String listAtr, String insert, String update, String show, String delete) {
        String listar = "<div style=\"text-align:center; background-color:#0B3D91; color:#ffffff; padding:20px; border-radius:8px; margin-bottom:25px;\">\n"
                + "    <h1 style=\"margin:0; font-size:24px;\">" + title + "</h1>\n"
                + "</div>\n"
                + "<div style=\"text-align:center; margin-bottom:20px;\">\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + list + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Listar</a>\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + listAtr + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Listar por atributo</a>\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + insert + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Insertar</a>\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + update + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Actualizar</a>\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + show + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Mostrar</a>\n"
                + "    <a href=\"mailto:grupo10sc@tecnoweb.org.bo?" + delete + "\" style=\"display:inline-block; margin:5px; padding:12px 25px; font-size:16px; font-weight:bold; text-align:center; text-decoration:none; color:#ffffff; background-color:#C28E0E; border-radius:10px;\">Eliminar</a>\n"
                + "</div>\n"
                + "<div style=\"margin:10px; text-align:center;\">\n"
                + "    <table style=\"width:100%; max-width:800px; margin:0 auto; border-collapse:collapse; background-color:#ffffff; border:1px solid #ddd;\">\n"
                + "        <thead>\n"
                + "            <tr style=\"background-color:#0B3D91; color:#ffffff;\">\n";

        // Encabezados de la tabla
        for (int j = 0; j < dato[0].length; j++) {
            listar += "<th style=\"padding:12px; text-align:left; font-size:14px;\">" + dato[0][j] + "</th>\n";
        }
        listar += "</tr>\n</thead>\n<tbody>\n";

        // Filas de la tabla
        for (int i = 1; i < dato.length; i++) {
            // Alternar colores manualmente
            String bgColor = (i % 2 == 0) ? "#f9f9f9" : "#ffffff";
            listar += "<tr style=\"background-color:" + bgColor + ";\">\n";
            for (int j = 0; j < dato[i].length; j++) {
                listar += "<td style=\"padding:12px; font-size:14px;\">" + dato[i][j] + "</td>\n";
            }
            listar += "</tr>\n";
        }

        listar += "</tbody>\n</table>\n</div>";

        return listar;
    }

    public String HTMLReportesEstadisticaServiciosMasSolicitados() {
        String base64Image = "";

        // 🔹 Datos estáticos de ejemplo
        String[][] dato = {
            {"Servicio", "Total"},
            {"Mantenimiento", "12"},
            {"Cintas Transportadora", "8"},
            {"Excavadora", "6"}
        };

        if (dato != null) {
            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            // 🔹 Llenar el dataset con los datos estáticos
            for (int i = 1; i < dato.length; i++) {
                String servicio = dato[i][0];
                int total = Integer.parseInt(dato[i][1]);
                dataset.addValue(total, "Servicios", servicio);
            }

            // 🔹 Crear el gráfico
            JFreeChart barChart = ChartFactory.createBarChart(
                    "Servicios Más Solicitados",
                    "Servicio",
                    "Cantidad de Reservas",
                    dataset
            );

            // 🔹 Convertir el gráfico a imagen Base64
            int width = 640;
            int height = 480;
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            try {
                ChartUtils.writeChartAsPNG(baos, barChart, width, height);
            } catch (IOException e) {
                e.printStackTrace();
            }

            base64Image = Base64.getEncoder().encodeToString(baos.toByteArray());
        }

        // 🔹 Generar el HTML
        String html = "<!DOCTYPE html>\n"
                + "<html lang=\"es\">\n"
                + "<head>\n"
                + "    <meta charset=\"UTF-8\">\n"
                + "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n"
                + "    <title>Reporte de Servicios Más Solicitados</title>\n"
                + "    <style>\n"
                + "        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; background-color: #f4f4f4; padding: 30px; }\n"
                + "        h1 { text-align: center; color: #333333; }\n"
                + "        table { margin: 20px auto; border-collapse: collapse; width: 60%; }\n"
                + "        th, td { border: 1px solid #dddddd; padding: 10px; text-align: center; }\n"
                + "        th { background-color: #e67e22; color: white; }\n"
                + "        img { display: block; margin: 0 auto; border-radius: 10px; }\n"
                + "    </style>\n"
                + "</head>\n"
                + "<body>\n"
                + "    <h1>📊 Servicios Más Solicitados</h1>\n"
                + "    <table>\n"
                + "        <tr><th>Servicio</th><th>Total de Reservas</th></tr>\n";

        // 🔹 Añadir los datos a la tabla HTML
        for (int i = 1; i < dato.length; i++) {
            html += "        <tr><td>" + dato[i][0] + "</td><td>" + dato[i][1] + "</td></tr>\n";
        }

        html += "    </table>\n"
                + "    <div style=\"text-align:center; margin-top:20px;\">\n"
                + "        <img src='data:image/png;base64," + base64Image + "' alt='Gráfico de Servicios Más Solicitados' style='max-width:600px;'>\n"
                + "    </div>\n"
                + "</body>\n"
                + "</html>";

        return html;
    }
    public void responderMensaje() {
        Lexer sintaxis = new Lexer();
        CommandDTO comando = sintaxis.analizarMensaje(this.mensajeEmisor.getAsunto());
        UserPresentation userPresentation = new UserPresentation();
        FichaPresentation fichaPresentation = new FichaPresentation();
        String tabla = "";
        String htmlContent;
        //ROLES
        String listRole = "subject=LIST[roles];&body=Listar roles";
        String listAtrRole = "subject=LIST[roles:id,nombre,descripcion];&body=Listar rol por Atributo";
        String insertRole = "subject=INSERT[roles:nombre=string,descripcion=string];&body=Insertar rol";
        String updateRole = "subject=UPDATE[roles:id=int,nombre=string,descripcion=string];&body=Actualizar rol";
        String showRole = "subject=SHOW[citas:id=number];&body=Mostrar rol";
        String deleteRole = "subject=DELETE[roles:id=number];&body=Eliminar rol";

        //CLIENTES
        String listClientes = "subject=LIST[clientes];&body=Listar clientes";
        String listAtrClientes = "subject=LIST[clientes:id,nombres,apellidos,email,nit];&body=Listar clientes por Atributo";
        String insertClientes = "subject=INSERT[clientes:nombres=string,apellidos=string,email=string,nit=number o 0];&body=Insertar clientes";
        String updateClientes = "subject=UPDATE[clientes:id=int,nombres=string,apellidos=string,email=string,nit=number o 0];&body=Actualizar clientes";
        String showClientes = "subject=SHOW[clientes:id=number];&body=Mostrar clientes";
        String deleteClientes = "subject=DELETE[clientes:id=number];&body=Eliminar clientes";

        //SERVICIOS
        String listServicios = "subject=LIST[servicios];&body=Listar servicios";
        String listAtrServicios = "subject=LIST[servicios:id,nombre,detalles,precio];&body=Listar servicios por Atributo";
        String insertServicios = "subject=INSERT[servicios:nombre=string,detalles=string,precio=double];&body=Insertar servicios";
        String updateServicios = "subject=UPDATE[servicios:id=int,nombre=string,detalles=string,precio=double];&body=Actualizar servicio";
        String showServicios = "subject=SHOW[servicios:id=number];&body=Mostrar servicio";
        String deleteServicios = "subject=DELETE[servicios:id=number];&body=Eliminar servicio";

        //RESERVAS
        String listReservas = "subject=LIST[reservas];&body=Listar reservas";
        String listAtrReservas = "subject=LIST[reservas:id,fecha,hora,estado,cliente_id];&body=Listar reservas por Atributo";
        String insertReservas = "subject=INSERT[reservas:fecha=string 09-10-2025,hora=string 10:00,estado=PENDIENTE O FINALIZADO,cliente_id=number];&body=Insertar reserva";
        String updateReservas = "subject=UPDATE[reservas:id=int,fecha=string 09-10-2025,hora=string 10:00,estado=PENDIENTE O FINALIZADO,cliente_id=number];&body=Actualizar reserva";
        String showReservas = "subject=SHOW[reservas:id=number];&body=Mostrar reserva";
        String deleteReservas = "subject=DELETE[reservas:id=number];&body=Eliminar reserva";

        //TICKETS
        String listTickets = "subject=LIST[tickets];&body=Listar tickets";
        String listAtrTickets = "subject=LIST[tickets:id,detalles,nro,estado,reserva_id];&body=Listar tickets por Atributo";
        String insertTickets = "subject=INSERT[tickets:detalles=string,nro=number,estado=ABIERTO o CERRADO,reserva_id=number];&body=Insertar ticket";
        String updateTickets = "subject=UPDATE[tickets:id=int,detalles=string,nro=number,estado=ABIERTO o CERRADO,reserva_id=number];&body=Actualizar ticket";
        String showTickets = "subject=SHOW[tickets:id=number];&body=Mostrar ticket";
        String deleteTickets = "subject=DELETE[tickets:id=number];&body=Eliminar ticket";

        //AVANCES
        String listAvances = "subject=LIST[avances];&body=Listar avances";
        String listAtrAvances = "subject=LIST[avances:id,notas,estado,foto,reserva_id];&body=Listar avances por Atributo";
        String insertAvances = "subject=INSERT[avances:notas=string,estado=PENDIENDTE O FINALIZADO,foto=string o null,reserva_id=number];&body=Insertar avances";
        String updateAvances = "subject=UPDATE[avances:id=int,notas=string,estado=PENDIENTE O FINALIZADO,foto=string o null,reserva_id=number];&body=Actualizar avances";
        String showAvances = "subject=SHOW[avances:id=number];&body=Mostrar avances";
        String deleteAvances = "subject=DELETE[avances:id=number];&body=Eliminar avances";

        //DEPOSITOS
        String listDepositos = "subject=LIST[depositos];&body=Listar depositos";
        String listAtrDepositos = "subject=LIST[depositos:id,comprobante,monto,saldo,tipo_pago,reserva_id];&body=Listar depositos por Atributo";
        String insertDepositos = "subject=INSERT[depositos:comprobante=string o null,monto=number,saldo=number,tipo_pago=CONTADO o CREDITO,reserva_id=number];&body=Insertar depositos";
        String updateDepositos = "subject=UPDATE[depositos:id=int,comprobante=string o null,monto=number,saldo=number,tipo_pago=CONTADO o CREDITO,reserva_id=number];&body=Actualizar depositos";
        String showDepositos = "subject=SHOW[depositos:id=number];&body=Mostrar depositos";
        String deleteDepositos = "subject=DELETE[depositos:id=number];&body=Eliminar depositos";

        //PAGOS
        String listPagos = "subject=LIST[pagos];&body=Listar depositos";
        String listAtrPagos = "subject=LIST[pagos:id,fecha,comprobante,monto,saldo,total,reserva_id];&body=Listar pagos por Atributo";
        String insertPagos = "subject=INSERT[pagos:fecha=string 16-10-2025,comprobante=string o null,monto=number,saldo=number,total=number,reserva_id=number];&body=Insertar pagos";
        String updatePagos = "subject=UPDATE[pagos:id=int,fecha=string 16-10-2025,comprobante=string o null,monto=number,saldo=number,total=number,reserva_id=number];&body=Actualizar pagos";
        String showPagos = "subject=SHOW[pagos:id=number];&body=Mostrar pagos";
        String deletePagos = "subject=DELETE[pagos:id=number];&body=Eliminar pagos";

        //PRESOPUESTOS
        String listPresupuesto = "subject=LIST[presupuestos];&body=Listar presupuestos";
        String listAtrPresupuesto = "subject=LIST[presupuestos:id,detalles,monto,telefono,email,servicio_id];&body=Listar presupuestos por Atributo";
        String insertPresupuesto = "subject=INSERT[presupuestos:detalles=string,monto=number,telefono=string,email=string,servicio_id=number];&body=Insertar presupuestos";
        String updatePresupuesto = "subject=UPDATE[presupuestos:id=int,detalles=string,monto=number,telefono=string,email=string,servicio_id=number];&body=Actualizar presupuestos";
        String showPresupuesto = "subject=SHOW[presupuestos:id=number];&body=Mostrar presupuestos";
        String deletePresupuesto = "subject=DELETE[presupuestos:id=number];&body=Eliminar presupuestos";

        //RESERVA_SERVICIOS
        String listReservaServicios = "subject=LIST[reserva_servicios];&body=Listar reserva_servicios";
        String listAtrReservaServicios = "subject=LIST[reserva_servicios:id,reserva_id,servicio_id];&body=Listar reserva_servicios por Atributo";
        String insertReservaServicios = "subject=INSERT[reserva_servicios:reserva_id=id reserva,servicio_id=id servicio];&body=Insertar reserva_servicios";
        String updateReservaServicios = "subject=UPDATE[reserva_servicios:id=int,reserva_id=id reserva,servicio_id=id servicio];&body=Actualizar reserva_servicios";
        String showReservaServicios = "subject=SHOW[reserva_servicios:id=number];&body=Mostrar reserva_servicios";
        String deleteReservaServicios = "subject=DELETE[reserva_servicios:id=number];&body=Eliminar reserva_servicios";

        //REPORTES Y ESTDISTICAS
        String ingresos = "subject=LIST[];&body=Reporte Ingresos";
        String medicos = "subject=LIST[];&body=Reporte Asistencia";
        String servicios = "subject=LIST[];&body=Reporte Estudiantes";
        System.out.println("Comando: " + comando.getCommand());
        System.out.println(comando.getParameters());
        //user
        String updateUser = "subject=UPDATE[users:id=number,ci=string,name=string,lastname=string,fecha_nacimiento=date,foto=string,direccion=string,gender=string,celular=string,email=string,password=string,nit=string,razon_social=string];&body=Actualizar usuario";

        //pagos
        String insertPago = "subject=INSERT[pagos:nit=string,razon_social=string,email=string,celular=string,trabajador=string,servicio=string,horario=string,tipo_servicio=string,costo=float,forma_pago=string,paciente_id=number,ficha_id=number];&body=Insertar pago por qr";
        //servicios
        String listServicio = "subject=LIST[servicios];&body=Listar servicios";
        String listAtrServicio = "subject=LIST[servicios:id,nombre,foto,costo,sala_id,tipo_servicio_id];&body=Listar servicios por atributo";
        String insertServicio = "subject=INSERT[servicios:nombre=string,foto=string or null,costo=float,sala_id=number,tipo_servicio_id=number];&body=Insertar servicios";
        String updateServicio = "subject=UPDATE[servicios:id=number,nombre=string,foto=string or null,costo=float,sala_id=number,tipo_servicio_id=number];&body=Actualizar servicios";
        String showServicio = "subject=SHOW[servicios:id=number];&body=Mostrar servicios";
        String deleteServicio = "subject=DELETE[servicios:id=number];&body=Eliminar servicios";

        switch (comando.getCommand()) {
            case "START"://Empezar, mandar la vista de los casos de uso del sistema
                System.out.println("Mostrar opciones de inicio");
                this.clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), "Empezando...", startHTML());
                break;
            case "HELP"://Enviar la vista con los comandos
                System.out.println("Mostrar help");
                this.clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), mensajeEmisor.getAsunto(), helpHTML());
                break;
            case "ATENTIONS"://Enviar la vista con los comandos
                System.out.println("Mostrar Estadisticas");
                this.clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), mensajeEmisor.getAsunto(), HTMLReportesEstadisticaServiciosMasSolicitados());
                break;
            case "LIST":
                tabla = comando.getNameTable();
                if (comando.getParameters().length == 1) {//Si es un list sin atributos, realizar un all de la tabla
                    switch (tabla) {//Verificamos que tabla vamos a Listar de la base de datos
                        case "users":
                            response = userService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de usuarios
                                htmlContent = userPresentation.listarUserHTML(response.getTitle(), response.getData());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "roles":
                            response = roleService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de roles
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "clientes":
                            response = clienteService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de clientes
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "servicios":
                            response = servicioService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de servicios
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "reservas":
                            response = reservaService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de reservas
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "tickets":
                            response = ticketService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de tickets
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "avances":
                            response = avanceService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de avances
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "depositos":
                            response = depositoService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de depositos
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listDepositos, listAtrDepositos, insertDepositos, updateDepositos, showDepositos, deleteDepositos);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "pagos":
                            response = pagoService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de pagos
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "presupuestos":
                            response = presupuestoService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de presupuestos
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "reserva_servicios":
                            response = reservaServicioService.all();
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de presupuestos
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listReservaServicios, listAtrReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;

                    }
                } else {//Si es un list con atributos, realizar un select con los atributos 
                    switch (tabla) {//Verificamos que tabla vamos a Listar de la base de datos
                        case "users":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = userService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de usuarios
                                htmlContent = userPresentation.listarUserHTML(response.getTitle(), response.getData());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "roles":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = roleService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de roles
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "clientes":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = clienteService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de salas
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "servicios":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = servicioService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de horarios
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "reservas":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = reservaService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de gestiones
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "tickets":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = ticketService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de estudiantes
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "avances":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = avanceService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de credenciales
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "depositos":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = depositoService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de ingresos
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listDepositos, listAtrDepositos, insertDepositos, updateDepositos, showDepositos, deleteDepositos);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "pagos":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = pagoService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de salidas
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "presupuestos":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = presupuestoService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de salidas
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                        case "reserva_servicios":
                            System.out.println("getAttributesName: " + comando.getAttributesName().length);
                            response = reservaServicioService.listAtr(comando.getAttributesName(), comando.getAttributesNameToString());
                            if (response.getError() == null) {//Enviar por SMTP una vista con la lista de salidas
                                htmlContent = listarHTML(response.getTitle(), response.getData(), listReservaServicios, listReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                            } else {//Enviar una vista de error
                                htmlContent = errorHTML(response.getError());
                                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                            }
                            break;
                    }
                }
                break;
            case "INSERT":
                tabla = comando.getNameTable();
                switch (tabla) {
                    case "users":
                        response = userService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = userPresentation.listarUserHTML(response.getTitle(), response.getData());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "roles":
                        response = roleService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "clientes":
                        response = clienteService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "servicios":
                        response = servicioService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "reservas":
                        response = reservaService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "tickets":
                        response = ticketService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "avances":
                        response = avanceService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "depositos":
                        response = depositoService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listDepositos, listAtrDepositos, insertDepositos, updateDepositos, showDepositos, deleteDepositos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "pagos":
                        response = pagoService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "presupuestos":
                        response = presupuestoService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "reserva_servicios":
                        response = reservaServicioService.create(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservaServicios, listAtrReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                }
                break;
            case "UPDATE":
                tabla = comando.getNameTable();
                switch (tabla) {
                    case "users":
                        response = userService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            response = userService.all();
                            htmlContent = userPresentation.listarUserHTML(response.getTitle(), response.getData());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "roles":
                        response = roleService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "clientes":
                        response = clienteService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "servicios":
                        response = servicioService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "reservas":
                        response = reservaService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "tickets":
                        response = ticketService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "avances":
                        response = avanceService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "depositos":
                        response = depositoService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listDepositos, listAtrDepositos, insertDepositos, updateDepositos, showDepositos, deleteDepositos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "pagos":
                        response = pagoService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "presupuestos":
                        response = presupuestoService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "reserva_servicios":
                        response = reservaServicioService.update(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservaServicios, listAtrReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                }
                break;
            case "SHOW":
                tabla = comando.getNameTable();
                switch (tabla) {
                    case "users":
                        response = userService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = userPresentation.listarUserHTML(response.getTitle(), response.getData());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "roles":
                        response = roleService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "clientes":
                        response = clienteService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "servicios":
                        response = servicioService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "reservas":
                        response = reservaService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "tickets":
                        response = ticketService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "avances":
                        response = avanceService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "depositos":
                        response = depositoService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listDepositos, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "pagos":
                        response = pagoService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "presupuestos":
                        response = presupuestoService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "reserva_servicios":
                        response = reservaServicioService.find(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), response.getData(), listReservaServicios, listAtrReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                }
                break;
            case "DELETE":
                tabla = comando.getNameTable();
                switch (tabla) {
                    case "users":
                        response = userService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = userPresentation.listarUserHTML(response.getTitle(), userService.all().getData());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "roles":
                        response = roleService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), roleService.all().getData(), listRole, listAtrRole, insertRole, updateRole, showRole, deleteRole);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "clientes":
                        response = clienteService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), clienteService.all().getData(), listClientes, listAtrClientes, insertClientes, updateClientes, showClientes, deleteClientes);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "servicios":
                        response = servicioService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), servicioService.all().getData(), listServicios, listAtrServicios, insertServicios, updateServicios, showServicios, deleteServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "reservas":
                        response = reservaService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), reservaService.all().getData(), listReservas, listAtrReservas, insertReservas, updateReservas, showReservas, deleteReservas);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "tickets":
                        response = ticketService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), ticketService.all().getData(), listTickets, listAtrTickets, insertTickets, updateTickets, showTickets, deleteTickets);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "avances":
                        response = avanceService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), avanceService.all().getData(), listAvances, listAtrAvances, insertAvances, updateAvances, showAvances, deleteAvances);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "depositos":
                        response = depositoService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), depositoService.all().getData(), listDepositos, listAtrDepositos, insertDepositos, updateDepositos, showDepositos, deleteDepositos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "pagos":
                        response = pagoService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), pagoService.all().getData(), listPagos, listAtrPagos, insertPagos, updatePagos, showPagos, deletePagos);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;

                    case "presupuestos":
                        response = presupuestoService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), presupuestoService.all().getData(), listPresupuesto, listAtrPresupuesto, insertPresupuesto, updatePresupuesto, showPresupuesto, deletePresupuesto);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                    case "reserva_servicios":
                        response = reservaServicioService.delete(comando.getAttributesValue());
                        System.out.println(response.getTitle());
                        if (response.getError() == null) {
                            htmlContent = listarHTML(response.getTitle(), reservaServicioService.all().getData(), listReservaServicios, listAtrReservaServicios, insertReservaServicios, updateReservaServicios, showReservaServicios, deleteReservaServicios);
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);//ENVIANDO RESPUESTA
                        } else {
                            htmlContent = errorHTML(response.getError());
                            clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), response.getTitle(), htmlContent);
                        }
                        break;
                }
                break;
            default:
                htmlContent = errorHTML("Error sintaxis no válida");
                clientSMTP.enviarCorreo(mensajeEmisor.getCorreo(), "Error", htmlContent);
        }
        System.out.println("FIN DEL HILO");
    }
}
