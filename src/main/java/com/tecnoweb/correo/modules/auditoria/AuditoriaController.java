package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController() {
        this.auditoriaService = new AuditoriaService();
    }

    public ResponseDTO filtrarAuditoria(String[][] data, String emailPropietario) {
        return auditoriaService.filtrarAuditoria(data, emailPropietario);
    }
}
