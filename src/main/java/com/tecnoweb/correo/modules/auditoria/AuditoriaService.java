package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import com.tecnoweb.correo.shared.infra.db.models.User;

import java.time.LocalDateTime;

public class AuditoriaService {

    private final AuditoriaRepository repository = new AuditoriaRepository();

    /**
     * Registra una acción en la base de datos de auditoría.
     * @param accion Descripción de la acción (ej. "CREAR_PRODUCTO")
     * @param datosNuevos Información adicional del cambio
     * @param usuario Usuario que realiza la acción (debes obtenerlo de tu contexto de sesión)
     */
    public void registrarAccion(String accion, String datosNuevos, User usuario) {
        try {
            Auditoria auditoria = new Auditoria();
            auditoria.setAccion(accion);
            auditoria.setDatosNuevos(datosNuevos);
            auditoria.setFechaHora(LocalDateTime.now());
            auditoria.setUser(usuario);

            repository.save(auditoria);
        } catch (Exception e) {
            // Es buena práctica loguear el error sin interrumpir el flujo principal del negocio
            System.err.println("Error al registrar auditoría: " + e.getMessage());
        }
    }
}
