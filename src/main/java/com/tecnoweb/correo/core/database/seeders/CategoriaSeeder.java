package com.tecnoweb.correo.core.database.seeders;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.logging.Bitacora;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Inserta las categorias de soporte universitario y Moodle en la tabla {@code categoria}
 * si aun no existen.
 */
public final class CategoriaSeeder {

    private static final String ORIGEN_LOG = "CATEGORIA_SEEDER";

    private record DefinicionCategoria(String nombre, String descripcion) {
    }

    private static final List<DefinicionCategoria> CATEGORIAS_POR_DEFECTO = List.of(
            new DefinicionCategoria(
                    "Acceso y Cuentas",
                    "Problemas de inicio de sesion, recuperacion de contrasena, cuenta bloqueada o correo institucional"),
            new DefinicionCategoria(
                    "Moodle - Cursos y Matriculacion",
                    "Materias faltantes, errores de matriculacion, acceso a aulas virtuales y sincronizacion de grupos"),
            new DefinicionCategoria(
                    "Moodle - Actividades y Evaluaciones",
                    "Incidencias con entrega de tareas, cuestionarios, examenes en linea, foros y calificaciones"),
            new DefinicionCategoria(
                    "Moodle - Recursos y Contenidos",
                    "Problemas para subir, descargar o visualizar archivos, videos, enlaces y material docente"),
            new DefinicionCategoria(
                    "Sistema Academico e Inscripciones",
                    "Consultas y fallos relacionados con inscripcion de materias, horarios, historial academico y notas"),
            new DefinicionCategoria(
                    "Infraestructura y Conectividad",
                    "Fallas de red Wi-Fi del campus, laboratorios, equipos de aula o servicios universitarios en linea"),
            new DefinicionCategoria(
                    "Certificados y Tramites Digitales",
                    "Soporte para solicitudes de constancias, certificados digitales, carnet universitario y tramites"),
            new DefinicionCategoria(
                    "Soporte General",
                    "Otras consultas tecnicas o solicitudes de ayuda universitaria no cubiertas por las demas categorias")
    );

    private CategoriaSeeder() {
    }

    public static void sembrarSiNoExiste() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        EntityTransaction transaccion = gestor.getTransaction();
        int creadas = 0;

        try {
            transaccion.begin();
            for (DefinicionCategoria definicion : CATEGORIAS_POR_DEFECTO) {
                Long existentes = gestor.createQuery(
                                "SELECT COUNT(c) FROM Categoria c WHERE LOWER(c.nombre) = LOWER(:nombre)",
                                Long.class)
                        .setParameter("nombre", definicion.nombre())
                        .getSingleResult();

                if (existentes == 0L) {
                    Categoria categoria = new Categoria();
                    categoria.setNombre(definicion.nombre());
                    categoria.setDescripcion(definicion.descripcion());
                    categoria.setActivo(true);
                    gestor.persist(categoria);
                    creadas++;
                }
            }
            transaccion.commit();
            Bitacora.informar(ORIGEN_LOG, "Categorias verificadas. Categorias nuevas insertadas: " + creadas);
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
