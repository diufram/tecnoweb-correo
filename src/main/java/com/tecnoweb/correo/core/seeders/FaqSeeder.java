package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.List;

public class FaqSeeder {
    private record PreguntaFrecuente(String pregunta, String respuesta) {
    }

    private static final List<PreguntaFrecuente> PREGUNTAS_FRECUENTES = List.of(
            new PreguntaFrecuente(
                    "Olvidé mi contraseña",
                    "Ingresa a la plataforma, pulsa 'Olvidé mi contraseña' e ingresa tu correo institucional. "
                            + "Recibirás un enlace para crear una nueva contraseña."),
            new PreguntaFrecuente(
                    "Cómo cambio mi contraseña",
                    "Ingresa a la plataforma, abre el menú de tu perfil, entra a 'Preferencias' y luego a "
                            + "'Cambiar contraseña'. Ingresa la contraseña actual y la nueva."),
            new PreguntaFrecuente(
                    "Cuándo aparecerá la materia que recién inscribí",
                    "Después de inscribirte, la materia puede tardar en sincronizarse con la plataforma. "
                            + "Si pasado un día hábil no la ves, abre un ticket indicando la materia y tu grupo."),
            new PreguntaFrecuente(
                    "Por qué mi cuenta está bloqueada",
                    "Tu cuenta puede bloquearse por varios intentos fallidos de ingreso. Espera unos minutos "
                            + "e intenta de nuevo; si sigue bloqueada, abre un ticket para que un técnico la revise."),
            new PreguntaFrecuente(
                    "No me llega el correo para recuperar mi contraseña",
                    "Revisa la carpeta de spam y confirma que usas tu correo institucional. Si pasados unos "
                            + "minutos no llega, abre un ticket para que un técnico verifique tu correo registrado."),
            new PreguntaFrecuente(
                    "Cómo subo una tarea",
                    "Entra al curso, abre la tarea y pulsa 'Agregar entrega'. Arrastra el archivo o usa el botón "
                            + "de subir, luego pulsa 'Guardar cambios'. Si la tarea lo pide, confirma con 'Enviar tarea'."),
            new PreguntaFrecuente(
                    "Qué tamaño y formato de archivo puedo subir en una tarea",
                    "El tamaño máximo y los formatos permitidos aparecen debajo del área de entrega y los define "
                            + "el docente. Si tu archivo es muy grande, comprímelo en .zip o conviértelo a PDF."),
            new PreguntaFrecuente(
                    "Cómo sé si mi tarea se entregó correctamente",
                    "Abre la tarea y revisa el 'Estado de la entrega': debe decir 'Enviado para calificar' y "
                            + "mostrar tu archivo. Si dice 'Borrador', aún falta pulsar 'Enviar tarea'."),
            new PreguntaFrecuente(
                    "Qué hago si el cuestionario se cerró antes de terminar",
                    "Los cuestionarios se cierran al acabar el tiempo y se envía lo que respondiste. No intentes "
                            + "otro intento; abre un ticket indicando el curso, el cuestionario y la hora del problema."),
            new PreguntaFrecuente(
                    "Dónde veo mis calificaciones",
                    "Entra al curso y abre 'Calificaciones' en el menú del curso. Si una nota no aparece, puede "
                            + "que el docente aún no la publique; consulta primero con tu docente."),
            new PreguntaFrecuente(
                    "Por qué no puedo descargar un archivo del curso",
                    "Prueba con otro navegador o en una ventana privada y revisa que no tengas bloqueadas las "
                            + "descargas. Si el archivo sigue sin abrir, abre un ticket con el nombre del curso y del archivo."),
            new PreguntaFrecuente(
                    "Cómo participo en un foro",
                    "Entra al foro desde el curso, pulsa 'Añadir un nuevo tema' o 'Responder' en un tema existente, "
                            + "escribe tu mensaje y pulsa 'Enviar al foro'."),
            new PreguntaFrecuente(
                    "Cómo configuro las notificaciones de Moodle en mi correo",
                    "Abre el menú de tu perfil, entra a 'Preferencias' y luego a 'Preferencias de notificación'. "
                            + "Ahí eliges qué avisos llegan por correo. Revisa también tu carpeta de spam."),
            new PreguntaFrecuente(
                    "Cómo entro a una clase virtual",
                    "Entra al curso y abre la actividad de videoconferencia a la hora indicada. Permite el acceso "
                            + "al micrófono y la cámara en el navegador. Si no carga, prueba con Chrome o Firefox actualizados."),
            new PreguntaFrecuente(
                    "Cómo uso la aplicación móvil de Moodle",
                    "Instala 'Moodle' desde la tienda de tu celular, escribe la dirección de la plataforma e "
                            + "ingresa con tu usuario y contraseña. Si no sincroniza, cierra sesión y vuelve a entrar."),
            new PreguntaFrecuente(
                    "Qué navegador debo usar si la plataforma no carga bien",
                    "Usa la última versión de Chrome, Firefox o Edge. Si ves páginas en blanco o errores, borra la "
                            + "caché del navegador o prueba en una ventana privada; si persiste, abre un ticket."),
            new PreguntaFrecuente(
                    "Cómo cambio mi foto o mis datos de perfil",
                    "Abre el menú de tu perfil, entra a 'Perfil' y pulsa 'Editar perfil'. Algunos datos, como el "
                            + "correo institucional, solo los puede cambiar un técnico: en ese caso abre un ticket."));

    private final Logger logger;

    public FaqSeeder(Logger logger) {
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        Usuario autor = buscarAutor();
        List<Faq> existentes = Faq.listar();
        List<PreguntaFrecuente> faltantes = PREGUNTAS_FRECUENTES.stream()
                .filter(pregunta -> noExiste(existentes, pregunta))
                .toList();
        faltantes.forEach(pregunta -> crear(autor, pregunta));
        logger.informar("FAQ verificadas. FAQ nuevas insertadas: " + faltantes.size());
    }

    private Usuario buscarAutor() {
        return Usuario.listar().stream()
                .filter(usuario -> RolSistema.DIRECTOR.getCodigo().equals(usuario.getRolCodigo()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró un usuario DIRECTOR. Ejecuta UsuarioSeeder primero."));
    }

    private boolean noExiste(List<Faq> existentes, PreguntaFrecuente pregunta) {
        return existentes.stream().noneMatch(faq -> faq.getPregunta().equalsIgnoreCase(pregunta.pregunta()));
    }

    private void crear(Usuario autor, PreguntaFrecuente pregunta) {
        Faq faq = new Faq();
        faq.setUsuario(autor);
        faq.setPregunta(pregunta.pregunta());
        faq.setRespuesta(pregunta.respuesta());
        faq.crear();
    }
}
