package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController() {
        this.auditoriaService = new AuditoriaService();
    }

    public void filtrarAuditoria(String[][] data, String email, MailCredentials credentials) {
        auditoriaService.filtrarAuditoria(data, email, credentials);
    }
}
