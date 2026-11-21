package com.tecnoweb.correo.core.database.seeders;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Rol;
import com.tecnoweb.correo.core.logging.Bitacora;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import com.tecnoweb.correo.modules.rol.RolSistema;
import java.util.Arrays;
import java.util.List;

public final class RolSeeder {
    private static final String ORIGEN_LOG = "ROL_SEEDER";

    private static final List<String> ROLES_POR_DEFECTO = Arrays.stream(RolSistema.values()).map(Enum::name).toList();

    private RolSeeder() {
    }

    public static void sembrarSiNoExiste() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        EntityTransaction transaccion = gestor.getTransaction();
        int creados = 0;

        try {
            transaccion.begin();
            for (String nombre : ROLES_POR_DEFECTO) {
                Long existentes = gestor.createQuery(
                                "SELECT COUNT(r) FROM Rol r WHERE UPPER(r.nombre) = UPPER(:nombre)",
                                Long.class)
                        .setParameter("nombre", nombre)
                        .getSingleResult();

                if (existentes == 0L) {
                    Rol rol = new Rol();
                    rol.setNombre(nombre);
                    gestor.persist(rol);
                    creados++;
                }
            }
            transaccion.commit();
            Bitacora.informar(ORIGEN_LOG, "Roles verificados. Roles nuevos insertados: " + creados);
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }
}
