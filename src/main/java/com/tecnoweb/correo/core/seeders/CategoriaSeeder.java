package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Categoria;
import java.util.List;

public class CategoriaSeeder {
    private record CategoriaBase(String nombre, String descripcion) {
    }

    static final List<String> NOMBRES;

    private static final List<CategoriaBase> CATEGORIAS = List.of(
            new CategoriaBase("Acceso y contraseña",
                    "No puede iniciar sesión, olvidó o quiere cambiar la contraseña, cuenta bloqueada."),
            new CategoriaBase("Matriculación en cursos",
                    "El curso o la materia no aparece, inscripción o grupo incorrecto, acceso denegado al curso."),
            new CategoriaBase("Envío de tareas",
                    "Error al subir archivos, tamaño o formato no permitido, plazo vencido, entrega no registrada."),
            new CategoriaBase("Cuestionarios y exámenes",
                    "El cuestionario no carga, se cierra solo, el tiempo terminó antes o los intentos se agotaron."),
            new CategoriaBase("Calificaciones",
                    "Nota que no aparece o es incorrecta, libro de calificaciones, retroalimentación no visible."),
            new CategoriaBase("Recursos y archivos del curso",
                    "No abre o no descarga los PDF, videos o enlaces publicados en el curso."),
            new CategoriaBase("Foros y mensajería",
                    "No puede publicar en los foros, los mensajes no llegan o hay problemas con las suscripciones."),
            new CategoriaBase("Notificaciones por correo",
                    "No llegan los avisos de Moodle al correo o llegan duplicados."),
            new CategoriaBase("Videoconferencias",
                    "Problemas para entrar a las clases en vivo (BigBlueButton, Zoom o Meet integrados)."),
            new CategoriaBase("Aplicación móvil",
                    "La app de Moodle no sincroniza, no inicia sesión o muestra errores."),
            new CategoriaBase("Navegador y rendimiento",
                    "La plataforma está lenta, muestra páginas en blanco o tiene problemas de caché o "
                            + "compatibilidad con el navegador."),
            new CategoriaBase("Perfil de usuario",
                    "Cambiar la foto, el correo o los datos personales del perfil."));

    static {
        NOMBRES = CATEGORIAS.stream().map(CategoriaBase::nombre).toList();
    }

    private final Logger logger;

    public CategoriaSeeder(Logger logger) {
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        long creadas = CATEGORIAS.stream().filter(this::sembrar).count();
        logger.informar("Categorías verificadas. Categorías nuevas insertadas: " + creadas);
    }

    private boolean sembrar(CategoriaBase base) {
        if (Categoria.buscarPorNombre(base.nombre()).isPresent()) {
            return false;
        }
        Categoria categoria = new Categoria();
        categoria.setNombre(base.nombre());
        categoria.setDescripcion(base.descripcion());
        categoria.setActivo(true);
        categoria.crear();
        return true;
    }
}
