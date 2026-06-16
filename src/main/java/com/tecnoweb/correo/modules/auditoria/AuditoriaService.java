package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import com.tecnoweb.correo.shared.infra.db.models.User;
import java.time.LocalDateTime;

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
}
