package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService() {
        this.auditoriaRepository = new AuditoriaRepository();
    }

    public void registrarAccion(String accion, String datosNuevos, User usuario) {
        if (usuario == null) {
            return;
        }

        Auditoria auditoria = new Auditoria();
        auditoria.setAccion(accion);
        auditoria.setDatosNuevos(datosNuevos);
        auditoria.setFechaHora(LocalDateTime.now());
        auditoria.setUser(usuario);
        auditoriaRepository.registrarAccion(auditoria);
    }

    public void registrarAccion(String accion, String datosNuevos, String emailUsuario) {
        if (emailUsuario == null || emailUsuario.isBlank()) {
            return;
        }
        registrarAccion(accion, datosNuevos, auditoriaRepository.findUserByEmail(emailUsuario));
    }

    public void filtrarAuditoria(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            User usuario = auditoriaRepository.findUserByEmail(email);
            if (usuario == null) {
                smtpService.mensaje(email, new ResponseDTO("Historial de auditoria", null, "El remitente no esta registrado"));
                return;
            }

            if (!esPropietario(email)) {
                smtpService.mensaje(email, new ResponseDTO("Historial de auditoria", null, "Solo los propietarios pueden consultar auditoria"));
                return;
            }

            String accion = getValue(data, "accion");
            LocalDateTime desde = parseDateTime(getValue(data, "desde"));
            LocalDateTime hasta = parseDateTime(getValue(data, "hasta"));
            String emailUsuario = getValue(data, "email_usuario");

            List<Auditoria> auditorias = auditoriaRepository.filtrarAuditoria(accion, desde, hasta, emailUsuario);
            if (auditorias.isEmpty()) {
                smtpService.mensaje(email, new ResponseDTO("Historial de auditoria", new String[][]{{"MENSAJE"}, {"No se encontraron registros de auditoria"}}, null));
                return;
            }

            smtpService.mensaje(email, new ResponseDTO("Historial de auditoria", auditoriasToResponse(auditorias), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Historial de auditoria", null, "Error al consultar auditoria: " + e.getMessage()));
        }
    }

    private boolean esPropietario(String email) {
        return auditoriaRepository.findPropietarioByEmail(email) != null;
    }

    private static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException e1) {
            try {
                return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
            } catch (DateTimeParseException e2) {
                return null;
            }
        }
    }

    private static String[][] auditoriasToResponse(List<Auditoria> auditorias) {
        String[][] result = new String[auditorias.size() + 1][];
        result[0] = new String[]{"ID", "ACCION", "FECHA_HORA", "USUARIO", "DATOS_NUEVOS"};
        for (int i = 0; i < auditorias.size(); i++) {
            Auditoria a = auditorias.get(i);
            User u = a.getUser();
            result[i + 1] = new String[]{
                    String.valueOf(a.getId()),
                    safe(a.getAccion()),
                    String.valueOf(a.getFechaHora()),
                    u == null ? "" : safe(u.getEmail()),
                    safe(a.getDatosNuevos())
            };
        }
        return result;
    }

    private static String getValue(String[][] data, String key) {
        if (data == null) {
            return null;
        }
        for (String[] pair : data) {
            if (pair != null && pair.length >= 2 && key.equalsIgnoreCase(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
