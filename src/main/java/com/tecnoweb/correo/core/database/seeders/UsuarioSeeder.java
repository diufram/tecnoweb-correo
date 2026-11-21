package com.tecnoweb.correo.core.database.seeders;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Rol;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.logging.Bitacora;
import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

/**
 * Inserta los usuarios iniciales (director, docente y estudiante de prueba) en la tabla
 * {@code usuario} si aun no existen.
 */
public final class UsuarioSeeder {

    private static final String ORIGEN_LOG = "USUARIO_SEEDER";
    private static final String CORREO_DIRECTOR_POR_DEFECTO = "erickaricari@gmail.com";
    private static final String CORREO_ESTUDIANTE = "diufram007@gmail.com";
    private static final String CORREO_DOCENTE = "rupertodelgado05@gmail.com";
    private static final String CONTRASENIA_POR_DEFECTO = "cambiar-esta-contrasenia";

    private UsuarioSeeder() {
    }

    public static void sembrarSiNoExiste() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        EntityTransaction transaccion = gestor.getTransaction();
        String contrasenia = resolverConfiguracion("SEED_CONTRASENIA", CONTRASENIA_POR_DEFECTO);

        try {
            transaccion.begin();
            sembrarUsuarioSiNoExiste(gestor, resolverCorreoDirector(), "DIRECTOR", "Admin", "Director", contrasenia);
            sembrarUsuarioSiNoExiste(gestor, CORREO_ESTUDIANTE, "ESTUDIANTE", "Matias", "Franco", contrasenia);
            sembrarUsuarioSiNoExiste(gestor, CORREO_DOCENTE, "DOCENTE", "Ruperto", "Delgado", contrasenia);
            transaccion.commit();
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    private static void sembrarUsuarioSiNoExiste(
            EntityManager gestor,
            String correo,
            String nombreRol,
            String nombre,
            String apellido,
            String contrasenia) {
        Long existentes = gestor.createQuery(
                        "SELECT COUNT(u) FROM Usuario u WHERE LOWER(u.correo) = LOWER(:correo)",
                        Long.class)
                .setParameter("correo", correo)
                .getSingleResult();

        if (existentes > 0L) {
            Bitacora.informar(ORIGEN_LOG, "El usuario " + nombreRol + " ya existe: " + correo);
            return;
        }

        Rol rol = gestor.createQuery(
                        "SELECT r FROM Rol r WHERE UPPER(r.nombre) = :nombreRol",
                        Rol.class)
                .setParameter("nombreRol", nombreRol)
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontro el rol " + nombreRol + ". Ejecuta RolSeeder primero."));

        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(contrasenia);
        usuario.setActivo(true);

        gestor.persist(usuario);
        Bitacora.exito(ORIGEN_LOG, "Usuario " + nombreRol + " sembrado: " + correo);
    }

    private static String resolverCorreoDirector() {
        return resolverConfiguracion("SEED_ADMIN_EMAIL", CORREO_DIRECTOR_POR_DEFECTO);
    }

    private static String resolverConfiguracion(String clave, String valorPorDefecto) {
        String delEntorno = System.getenv(clave);
        if (delEntorno != null && !delEntorno.isBlank()) {
            return delEntorno.trim();
        }
        String delArchivoEnv = Dotenv.configure().ignoreIfMissing().load().get(clave);
        if (delArchivoEnv != null && !delArchivoEnv.isBlank()) {
            return delArchivoEnv.trim();
        }
        return valorPorDefecto;
    }
}
