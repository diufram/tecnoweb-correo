package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.json.JSONObject;

/**
 * Siembra un volumen ejemplar y rápido de datos (50 tickets, usuarios adicionales de soporte y solicitantes,
 * conversaciones con el bot, mensajes, pausas, reasignaciones, reaperturas, historial y notificaciones)
 * optimizado con inserciones SQL multi-fila para ejecutarse en pocos segundos incluso por túnel SSH remoto.
 */
public class TicketVolumenSeeder {
    public static final int MINIMO_TICKETS_VOLUMEN = 40;
    public static final int TOTAL_TICKETS_OBJETIVO = 50;
    private static final String DOMINIO_HILO = "mesa-ayuda.uagrm.edu.bo";
    private static final String CONTRASENIA_DEMO = "password";

    private record UsuarioDemo(String ci, String correo, RolSistema rol, String nombre, String apellido) {
    }

    private record PerfilTecnico(Usuario usuario, double frtBaseHoras, double factorVelocidadSla) {
    }

    private record PlantillaProblema(int indiceCategoriaPrincipal, Integer indiceCategoriaSecundaria,
            String prioridadSugerida, String asunto, String descripcion, String respuestaSoporte,
            String respuestaCliente, String solucionFinal) {
    }

    private record ConversacionDemo(String pregunta1, String respuestaBot1, String pregunta2, String respuestaBot2) {
    }

    private record FilaTicket(String codigo, String solicitanteCi, String tecnicoCi, String prioridadCodigo,
            String asunto, String descripcion, String estado, String hilo, OffsetDateTime creacion,
            OffsetDateTime respuesta, OffsetDateTime resuelto, OffsetDateTime cierre, OffsetDateTime actualizacion) {
    }

    private record FilaTicketCategoria(Long categoriaId, String ticketCodigo) {
    }

    private record ParticipantePendiente(String usuarioCi, String rolParticipacion, OffsetDateTime fechaAccion) {
    }

    private record FilaAsignacion(String ticketCodigo, String estado, String tipoOrigen, String motivoSolicitud,
            OffsetDateTime creacion, OffsetDateTime actualizacion, List<ParticipantePendiente> participantes) {
    }

    private record FilaMensaje(String ticketCodigo, String usuarioCi, String tipoEmisor, String canalOrigen,
            String remitenteCorreo, String remitenteNombre, String cuerpo, OffsetDateTime fecha) {
    }

    private record FilaHistorial(String ticketCodigo, String tipoEvento, String mensaje, OffsetDateTime fecha) {
    }

    private record FilaNotificacion(String tipo, String titulo, String mensaje, String datosJson,
            OffsetDateTime fecha, List<String> destinatariosCi, boolean leida) {
    }

    private static final List<UsuarioDemo> TECNICOS_EXTRA = List.of(
            new UsuarioDemo("8812345", "ana.perez@uagrm.edu.bo", RolSistema.TECNICO, "Ana", "Pérez"),
            new UsuarioDemo("7421890", "luis.camacho@uagrm.edu.bo", RolSistema.TECNICO, "Luis", "Camacho"),
            new UsuarioDemo("6354910", "carla.mendoza@uagrm.edu.bo", RolSistema.TECNICO, "Carla", "Mendoza"));

    private static final List<UsuarioDemo> SOLICITANTES_EXTRA = List.of(
            new UsuarioDemo("7654321", "carlos.rojas@ficct.uagrm.edu.bo", RolSistema.ESTUDIANTE, "Carlos", "Rojas"),
            new UsuarioDemo("8120345", "maria.vargas@ficct.uagrm.edu.bo", RolSistema.ESTUDIANTE, "María", "Vargas"),
            new UsuarioDemo("8230456", "sofia.gutierrez@ficct.uagrm.edu.bo", RolSistema.ESTUDIANTE, "Sofía", "Gutiérrez"),
            new UsuarioDemo("8340567", "diego.morales@ficct.uagrm.edu.bo", RolSistema.ESTUDIANTE, "Diego", "Morales"),
            new UsuarioDemo("6120987", "jorge.salvatierra@uagrm.edu.bo", RolSistema.DOCENTE, "Jorge", "Salvatierra"),
            new UsuarioDemo("6230876", "lucia.justiniano@uagrm.edu.bo", RolSistema.DOCENTE, "Lucía", "Justiniano"),
            new UsuarioDemo("9120654", "gabriela.chavez@gmail.com", RolSistema.VISITANTE, "Gabriela", "Chávez"));

    private static final List<String> MATERIAS = List.of(
            "INF513 - Tecnología Web (Grupo SA)",
            "MAT101 - Cálculo I (Grupo SB)",
            "INF310 - Estructura de Datos II (Grupo SC)",
            "INF312 - Bases de Datos I (Grupo SA)",
            "INF418 - Inteligencia Artificial (Grupo SB)",
            "INF423 - Redes II (Grupo SA)",
            "INF512 - Ingeniería de Software II (Grupo SC)",
            "FIS102 - Física II (Grupo SD)");

    private static final List<String> MOTIVOS_CIERRE_MANUAL = List.of(
            "Ticket duplicado",
            "Solicitante resolvió el inconveniente por su cuenta",
            "Datos insuficientes tras varios recordatorios",
            "Consulta administrativa fuera de soporte Moodle");

    private static final List<PlantillaProblema> PLANTILLAS = List.of(
            new PlantillaProblema(0, 7, "ALTA",
                    "Cuenta bloqueada tras intentos de inicio de sesión en Moodle",
                    "Buenos días, intenté ingresar al aula virtual de %s y el sistema indica que mi cuenta fue bloqueada temporalmente, pero ya pasaron más de dos horas y sigo sin acceso.",
                    "Hola, verificamos el bloqueo por intentos fallidos en tu cuenta institucional. Hemos desbloqueado el acceso y enviado un enlace de restablecimiento; confírmanos por favor si ya puedes iniciar sesión.",
                    "Muchas gracias por responder, recibí el enlace y cambié mi clave, aunque al entrar en el navegador del laboratorio me volvió a pedir validación.",
                    "Se limpiaron las sesiones activas bloqueadas en el servidor de autenticación Moodle y se confirmó el acceso normal a tu cuenta."),
            new PlantillaProblema(1, null, "MEDIA",
                    "Materia inscrita en boleta no aparece en el aula virtual",
                    "Estimado equipo de soporte, adicioné la materia %s hace dos días en el sistema académico CPD, pero todavía no figura en mi tablero de cursos de Moodle.",
                    "Hola, estamos revisando la sincronización de tu registro con el grupo inscrito. ¿Podrías confirmarnos tu número de registro universitario y si realizaste cambio de grupo hoy?",
                    "Mi registro está activo y no hice cambio de grupo, solo adición regular; envío los datos solicitados.",
                    "Se ejecutó la sincronización manual de matrícula con CPD y ya estás habilitado en el aula virtual correspondiente."),
            new PlantillaProblema(2, 10, "ALTA",
                    "Error al subir archivo PDF en entrega de proyecto práctico",
                    "Buenas tardes, al intentar cargar mi informe en PDF (4.2 MB) para la tarea de %s, la barra se queda al 100%% y devuelve un error de conexión con el repositorio.",
                    "Revisamos la actividad de entrega del curso y detectamos una restricción de tipo MIME en el buzón. Ajustamos el parámetro; por favor intenta subir nuevamente el archivo en modo incógnito.",
                    "Probé en ventana privada y ahora ya me dejó cargar el borrador, pero el botón 'Enviar tarea definitiva' aparece deshabilitado.",
                    "Se habilitó la confirmación de envío en la configuración del módulo de tareas y verificamos que tu entrega quedó registrada como 'Enviado para calificar'."),
            new PlantillaProblema(3, null, "URGENTE",
                    "Cuestionario parcial se cerró inesperadamente durante el examen",
                    "Urgente por favor: estaba rindiendo el examen parcial en %s y a los 15 minutos se cerró la sesión sola marcando el intento como finalizado sin guardar las últimas preguntas.",
                    "Atendiendo de inmediato. Verificamos en los registros de Moodle un corte de sesión. Consultamos con el docente del curso para habilitar la extensión del intento desde donde quedaste.",
                    "El docente ya está al tanto en el aula y autorizó que me reabran los minutos restantes del cuestionario, quedo atento.",
                    "Se restauró la excepción de usuario en el cuestionario con los minutos restantes y se verificó el envío completo de tus respuestas."),
            new PlantillaProblema(4, null, "BAJA",
                    "Calificación del práctico 3 no se refleja en el libro de notas",
                    "Hola, en la materia %s el docente ya calificó mi práctico con retroalimentación, pero en el resumen del libro de calificaciones aparece con guion (-) y no suma al promedio.",
                    "Revisamos el libro de calificaciones del curso: la categoría de prácticos estaba oculta mientras se terminaba de revisar el paralelo. ¿Puedes verificar si ahora visualizas el ítem desglosado?",
                    "Ya veo la nota del práctico 3, solo que el porcentaje ponderado sigue apareciendo en cero en la fila total.",
                    "Se recalculó la fórmula de agregación ponderada del libro de calificaciones del curso y el promedio ya se muestra actualizado."),
            new PlantillaProblema(5, 10, "MEDIA",
                    "Videos y diapositivas PDF del tema 4 devuelven error 404",
                    "En el aula de %s los enlaces a las grabaciones y al PDF de apoyo del tema 4 muestran error de recurso no encontrado al intentar descargarlos.",
                    "Identificamos que los enlaces apuntaban a la copia de seguridad del semestre anterior. Regeneramos las referencias del repositorio de archivos; prueba abrir el primer PDF por favor.",
                    "El PDF del tema 4 ya descarga bien, pero el segundo enlace del material complementario aún redirige a una página en blanco.",
                    "Se restauraron todos los identificadores de contexto de los recursos del tema 4 y se comprobó la descarga correcta de cada archivo."),
            new PlantillaProblema(6, 7, "BAJA",
                    "No puedo publicar respuestas en el foro de consultas del curso",
                    "Buenas noches, en el foro de dudas de %s no me aparece el botón 'Responder' aunque estoy matriculado regularmente en la materia.",
                    "Verificamos que el foro está configurado por grupos separados y tu usuario figuraba sin subgrupo asignado dentro del aula. Te asignamos al grupo del paralelo; confirma si ya ves la opción.",
                    "¡Sí! Ya aparece el botón Responder en los hilos nuevos, muchas gracias.",
                    "Quedó corregida la pertenencia al grupo del curso y activada la suscripción automática de avisos para tu perfil."),
            new PlantillaProblema(7, null, "MEDIA",
                    "No llegan los correos de recuperación ni avisos del aula virtual",
                    "Desde la semana pasada no recibo ningún aviso de tareas ni notificaciones de %s en mi correo institucional, tampoco en la carpeta de spam.",
                    "Revisamos tus preferencias de notificación en Moodle y observamos que la salida por email estaba desactivada tras un rebote temporal. Reactivamos el canal y enviamos un aviso de prueba; ¿lo recibiste?",
                    "Acabo de revisar mi bandeja de entrada y ya entró el mensaje de prueba correctamente, muchas gracias.",
                    "Canal de notificaciones por correo verificado y preferencias de mensajería restablecidas para todas tus materias activas."),
            new PlantillaProblema(8, null, "URGENTE",
                    "Sala de videoconferencia BigBlueButton no inicia para clase en vivo",
                    "Soy participante de %s y al pulsar 'Unirse a la sesión' aparece el mensaje 'No se puede conectar con el servidor de conferencias (Error 500)' en plena hora de clase.",
                    "Detectamos saturación en uno de los nodos de videoconferencia. Reasignamos la sala del curso a un nodo activo y reiniciamos el conector LTI; intenta ingresar nuevamente ahora mismo.",
                    "Ya cargó la sala y pudimos entrar con audio, solo estaba fallando la opción de compartir pantalla para el presentador.",
                    "Se actualizaron los permisos de moderador LTI en la actividad de videoconferencia y la sesión quedó operando con normalidad."),
            new PlantillaProblema(9, 0, "BAJA",
                    "Aplicación móvil de Moodle muestra error de sitio inválido al sincronizar",
                    "Instalé la app oficial de Moodle en Android para revisar %s, pero al iniciar sesión sale 'Error de token WebService inválido' y no carga mis cursos.",
                    "El token móvil había expirado tras el último cambio de políticas de seguridad. Revocamos el token antiguo desde administración; cierra sesión en la app y vuelve a ingresar la URL institucional.",
                    "Cerré sesión y volví a autenticarme; ya cargaron las materias correctamente.",
                    "Servicio móvil WebService validado y token renovado correctamente para tu dispositivo."),
            new PlantillaProblema(10, null, "MEDIA",
                    "Pantalla en blanco al abrir actividades SCORM en navegador",
                    "Al abrir el laboratorio interactivo de %s en Chrome la pantalla queda totalmente en blanco y la consola marca bloqueo de cookies de sesión.",
                    "Ese comportamiento ocurre cuando el navegador bloquea el iframe del paquete SCORM o guarda caché corrupta. Configuramos cabeceras SameSite en el recurso; borra caché y vuelve a probar.",
                    "Después de limpiar la caché del navegador ya abrió la portada del módulo interactivo.",
                    "Se verificó el registro de avance SCORM en la base de datos del curso y la actividad guarda las puntuaciones sin inconvenientes."),
            new PlantillaProblema(11, null, "BAJA",
                    "Solicitud de corrección de correo institucional y apellidos en perfil",
                    "Por favor necesito actualizar mi apellido mal escrito y vincular mi nuevo correo institucional en mi perfil de Moodle para el curso %s, ya que el campo aparece bloqueado.",
                    "Los campos de identidad están protegidos para mantener consistencia con registro académico. Verificamos tus datos oficiales; confírmanos si el correo nuevo ya está activo para recibir mensajes.",
                    "Sí, mi nuevo correo institucional ya está activo y operativo desde ayer.",
                    "Se actualizaron tus datos personales en el directorio de usuarios de Moodle manteniendo tus calificaciones e historial de cursos."));

    private static final List<ConversacionDemo> CONVERSACIONES_BOT = List.of(
            new ConversacionDemo(
                    "Hola, olvidé mi contraseña del aula virtual y no puedo entrar a mis materias.",
                    "Para recuperar tu contraseña, ingresa a la portada de Moodle, pulsa '¿Olvidó su nombre de usuario o contraseña?' e introduce tu correo institucional para recibir el enlace de restablecimiento.",
                    "¡Muchas gracias! Ya me llegó el correo y pude cambiarla sin problema.",
                    "¡Excelente! Me alegra haberte ayudado. Esta conversación queda marcada como resuelta."),
            new ConversacionDemo(
                    "¿Cómo puedo verificar si mi tarea de Tecnología Web quedó entregada y no en borrador?",
                    "Ingresa a la actividad de la tarea y revisa la fila 'Estado de la entrega': debe indicar 'Enviado para calificar'. Si dice 'Borrador (no enviado)', pulsa el botón 'Enviar tarea' al final.",
                    "Era eso, estaba en borrador. Ya confirmé el envío, gracias.",
                    "Con gusto. Recuerda siempre verificar el estado 'Enviado para calificar'. ¡Éxitos en tu materia!"),
            new ConversacionDemo(
                    "Inscribí Cálculo I esta mañana pero todavía no me aparece en Moodle.",
                    "Las adiciones e inscripciones pueden demorar algunas horas en sincronizarse con Moodle. Si pasado un día hábil sigue sin aparecer, puedes abrir un ticket con INSERT_TICKET indicando materia y grupo.",
                    "Ya pasaron tres días hábiles desde mi inscripción y sigue sin aparecer ningún curso.",
                    "Entiendo. Como ya superó el plazo de sincronización automática, te recomiendo abrir un ticket formal con INSERT_TICKET para que un técnico revise tu matrícula con CPD."),
            new ConversacionDemo(
                    "¿Qué tamaño máximo de archivo puedo subir en una entrega de Moodle?",
                    "El límite de peso y los formatos aceptados aparecen justo debajo del cuadro de carga y los configura cada docente. Si pesa demasiado, te sugerimos comprimirlo en .zip o optimizar el PDF.",
                    "Perfecto, lo comprimí en PDF y bajó a 3 MB. Muchas gracias.",
                    "¡Qué buena noticia! Quedo a disposición por si tienes otra consulta sobre la plataforma."),
            new ConversacionDemo(
                    "Mi cuestionario parcial se cerró a mitad del intento por un error 500 del servidor.",
                    "Cuando un cuestionario se cierra por tiempo o fallo de red, Moodle guarda las respuestas marcadas hasta ese momento. No inicies otro intento y abre un ticket urgente indicando materia, examen y hora exacta.",
                    "Voy a enviar un ticket urgente ahora mismo para que habiliten mi intento.",
                    "De acuerdo, un técnico de soporte revisará los registros de tu intento apenas ingrese el ticket."),
            new ConversacionDemo(
                    "¿Cómo configuro para que Moodle me avise al correo cuando publican notas?",
                    "Abre tu menú de perfil arriba a la derecha, entra a 'Preferencias' -> 'Preferencias de notificación' y activa las casillas de Correo electrónico en las actividades de tareas y calificaciones.",
                    "Listo, ya activé todas las notificaciones por correo. ¡Gracias!",
                    "¡De nada! No olvides revisar que los mensajes no se filtren a la carpeta de correo no deseado."));

    private final HashContrasenia hash;
    private final Logger logger;

    public TicketVolumenSeeder(HashContrasenia hash, Logger logger) {
        this.hash = hash;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        long existentes = contarTicketsExistentes();
        if (existentes >= MINIMO_TICKETS_VOLUMEN) {
            logger.informar("Volumen de tickets ya cargado (" + existentes + " tickets existentes). Se omite.");
            return;
        }

        List<Categoria> categorias = Categoria.listar();
        List<Prioridad> prioridades = Prioridad.listar();
        if (categorias.isEmpty() || prioridades.isEmpty()) {
            throw new IllegalStateException(
                    "Debes ejecutar las semillas base primero (Rol, Categoria, Prioridad, Usuario, Faq).");
        }

        int aCrear = TOTAL_TICKETS_OBJETIVO - (int) existentes;
        logger.informar("Generando volumen ejemplar en lote (" + aCrear + " tickets + conversaciones del bot)...");

        Db.transaccion(() -> {
            String hashDemo = hash.hashear(CONTRASENIA_DEMO);
            OffsetDateTime ahora = OffsetDateTime.now().withNano(0);
            sembrarUsuariosAdicionalesEnLote(hashDemo, categorias, prioridades, ahora);

            List<Usuario> todosUsuarios = Usuario.listar();
            Usuario director = todosUsuarios.stream()
                    .filter(u -> u.isActivo() && RolSistema.DIRECTOR.getCodigo().equals(u.getRolCodigo()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("No existe un usuario DIRECTOR activo."));

            List<PerfilTecnico> tecnicos = construirPerfilesDeSoporte(todosUsuarios, director);
            List<Usuario> solicitantes = todosUsuarios.stream()
                    .filter(u -> u.isActivo() && (RolSistema.ESTUDIANTE.getCodigo().equals(u.getRolCodigo())
                            || RolSistema.DOCENTE.getCodigo().equals(u.getRolCodigo())
                            || RolSistema.VISITANTE.getCodigo().equals(u.getRolCodigo())))
                    .toList();
            if (solicitantes.isEmpty()) {
                throw new IllegalStateException("No existen usuarios solicitantes activos.");
            }

            Map<String, Prioridad> mapaPrioridades = new LinkedHashMap<>();
            prioridades.forEach(p -> mapaPrioridades.put(p.getCodigo(), p));

            Random rng = new Random(20260321L);
            int ticketsCreados = generarEInsertarTicketsEnLote(aCrear, categorias, mapaPrioridades, director, tecnicos,
                    solicitantes, ahora, rng);
            int chatsCreados = generarEInsertarConversacionesBotEnLote(solicitantes, ahora, rng);

            logger.exito("Volumen sembrado con éxito: " + ticketsCreados + " tickets, " + chatsCreados
                    + " conversaciones del bot, usuarios de demostración y notificaciones.");
            return null;
        });
    }

    private long contarTicketsExistentes() {
        return Db.consultarUno("SELECT count(*) FROM ticket", fila -> fila.getLong(1)).orElse(0L);
    }

    private void sembrarUsuariosAdicionalesEnLote(String hashContrasenia, List<Categoria> categorias,
            List<Prioridad> prioridades, OffsetDateTime ahora) {
        List<Rol> roles = Rol.listar();
        Set<String> codigosRolesInternos = roles.stream().filter(Rol::isEsInterno).map(Rol::getCodigo)
                .collect(Collectors.toSet());

        List<Usuario> existentes = Usuario.listar();
        Set<String> cisExistentes = existentes.stream().map(Usuario::getCi).collect(Collectors.toSet());
        Set<String> correosExistentes = existentes.stream().map(u -> u.getCorreo().toLowerCase())
                .collect(Collectors.toSet());

        List<UsuarioDemo> todosDemo = new ArrayList<>();
        todosDemo.addAll(TECNICOS_EXTRA);
        todosDemo.addAll(SOLICITANTES_EXTRA);

        List<Object> paramsUsuarios = new ArrayList<>();
        int nuevosUsuarios = 0;
        for (UsuarioDemo demo : todosDemo) {
            if (cisExistentes.contains(demo.ci()) || correosExistentes.contains(demo.correo().toLowerCase())) {
                continue;
            }
            boolean interno = codigosRolesInternos.contains(demo.rol().getCodigo());
            Collections.addAll(paramsUsuarios, demo.ci(), demo.rol().getCodigo(), demo.nombre(), demo.apellido(),
                    demo.correo(), hashContrasenia, interno, true, ahora, ahora);
            nuevosUsuarios++;
        }
        if (nuevosUsuarios > 0) {
            ejecutarMultiInsert(
                    "INSERT INTO usuario (ci, rol_codigo, nombre, apellido, correo, contrasenia, sesion, activo, fecha_creacion, fecha_actualizacion)",
                    10, nuevosUsuarios, "ON CONFLICT DO NOTHING", paramsUsuarios);
        }

        List<Object> paramsCat = new ArrayList<>();
        int filasCat = 0;
        List<Object> paramsPrio = new ArrayList<>();
        int filasPrio = 0;
        for (UsuarioDemo tec : TECNICOS_EXTRA) {
            for (Categoria c : categorias) {
                Collections.addAll(paramsCat, tec.ci(), c.getId(), ahora);
                filasCat++;
            }
            for (Prioridad p : prioridades) {
                Collections.addAll(paramsPrio, tec.ci(), p.getCodigo(), ahora);
                filasPrio++;
            }
        }
        if (filasCat > 0) {
            ejecutarMultiInsert("INSERT INTO usuario_categoria (usuario_ci, categoria_id, asignado_en)",
                    3, filasCat, "ON CONFLICT DO NOTHING", paramsCat);
        }
        if (filasPrio > 0) {
            ejecutarMultiInsert("INSERT INTO usuario_prioridad (usuario_ci, prioridad_codigo, asignado_en)",
                    3, filasPrio, "ON CONFLICT DO NOTHING", paramsPrio);
        }
    }

    private List<PerfilTecnico> construirPerfilesDeSoporte(List<Usuario> usuarios, Usuario director) {
        Map<String, Usuario> porCi = new LinkedHashMap<>();
        usuarios.stream().filter(Usuario::isActivo).forEach(u -> porCi.put(u.getCi(), u));
        List<PerfilTecnico> perfiles = new ArrayList<>();
        if (porCi.containsKey("8812345")) {
            perfiles.add(new PerfilTecnico(porCi.get("8812345"), 0.55, 0.38));
        }
        if (porCi.containsKey("7421890")) {
            perfiles.add(new PerfilTecnico(porCi.get("7421890"), 0.95, 0.50));
        }
        if (porCi.containsKey("4915112")) {
            perfiles.add(new PerfilTecnico(porCi.get("4915112"), 1.35, 0.62));
        }
        if (porCi.containsKey("6354910")) {
            perfiles.add(new PerfilTecnico(porCi.get("6354910"), 1.75, 0.72));
        }
        if (porCi.containsKey("52152165")) {
            perfiles.add(new PerfilTecnico(porCi.get("52152165"), 2.15, 0.80));
        }
        perfiles.add(new PerfilTecnico(director, 1.50, 0.58));
        return perfiles;
    }

    private int generarEInsertarTicketsEnLote(int cantidad, List<Categoria> categorias,
            Map<String, Prioridad> prioridades, Usuario director, List<PerfilTecnico> tecnicos,
            List<Usuario> solicitantes, OffsetDateTime ahora, Random rng) {
        // Obtiene los 50 códigos secuenciales en una sola consulta a PostgreSQL
        List<String> codigos = Db.consultar(
                "SELECT 'TCK-' || LPAD(nextval('seq_ticket')::text, 7, '0') FROM generate_series(1, ?)",
                fila -> fila.getString(1), cantidad);

        List<FilaTicket> tickets = new ArrayList<>(cantidad);
        List<FilaTicketCategoria> ticketCategorias = new ArrayList<>();
        List<FilaAsignacion> asignaciones = new ArrayList<>();
        List<FilaMensaje> mensajes = new ArrayList<>();
        List<FilaHistorial> historiales = new ArrayList<>();
        List<FilaNotificacion> notificaciones = new ArrayList<>();

        String[] codigosPrioridad = {"URGENTE", "ALTA", "MEDIA", "BAJA"};

        // Distribución proporcional de 50 tickets (escala dinámicamente si ya existían algunos):
        int limCerradoAuto = Math.round(cantidad * 0.36f);      // 18: CERRADO - CORRECTO
        int limCerradoManual = limCerradoAuto + Math.round(cantidad * 0.16f); // +8 (26): CERRADO - MANUAL
        int limResuelto = limCerradoManual + Math.round(cantidad * 0.12f);    // +6 (32): RESUELTO (< 40 h)
        int limEsperandoCliente = limResuelto + Math.round(cantidad * 0.14f); // +7 (39): ESPERANDO_POR_CLIENTE
        int limEsperandoSoporte = limEsperandoCliente + Math.round(cantidad * 0.14f); // +7 (46): CLIENTE_ESPERANDO_RESPUESTA
        // Restantes (46..49 = 4): EN_ESPERA (sin asignar)

        for (int i = 0; i < cantidad; i++) {
            PlantillaProblema plantilla = PLANTILLAS.get(i % PLANTILLAS.size());
            String materia = MATERIAS.get((i * 3 + rng.nextInt(MATERIAS.size())) % MATERIAS.size());
            Usuario solicitante = solicitantes.get((i * 5 + rng.nextInt(solicitantes.size())) % solicitantes.size());

            String prioridadCodigo = (i % 3 == 0)
                    ? codigosPrioridad[(i / 3) % codigosPrioridad.length]
                    : plantilla.prioridadSugerida();
            if (!prioridades.containsKey(prioridadCodigo)) {
                prioridadCodigo = prioridades.keySet().iterator().next();
            }
            Prioridad prioridad = prioridades.get(prioridadCodigo);

            Categoria cat1 = categorias.get(plantilla.indiceCategoriaPrincipal() % categorias.size());
            Categoria cat2 = (plantilla.indiceCategoriaSecundaria() != null && i % 3 == 0)
                    ? categorias.get(plantilla.indiceCategoriaSecundaria() % categorias.size())
                    : null;
            if (cat2 != null && cat2.getId().equals(cat1.getId())) {
                cat2 = null;
            }

            String codigo = codigos.get(i);
            String asunto = plantilla.asunto() + " - " + materia.split(" - ")[0];
            String descripcion = String.format(plantilla.descripcion(), materia);
            String hilo = "<" + UUID.randomUUID() + "@" + DOMINIO_HILO + ">";
            PerfilTecnico perfil = eleccionTecnico(tecnicos, i, rng);

            vincularCategoriasMem(ticketCategorias, codigo, cat1, cat2);

            if (i < limCerradoAuto) {
                armarCerradoAutomatico(i, limCerradoAuto, codigo, asunto, descripcion, hilo, prioridad, solicitante,
                        perfil, director, tecnicos, plantilla, ahora, rng, tickets, asignaciones, mensajes,
                        historiales);
            } else if (i < limCerradoManual) {
                armarCerradoManual(i - limCerradoAuto, limCerradoManual - limCerradoAuto, codigo, asunto, descripcion,
                        hilo, prioridad, solicitante, perfil, director, plantilla, ahora, rng, tickets, asignaciones,
                        mensajes, historiales);
            } else if (i < limResuelto) {
                int idx = i - limCerradoManual;
                armarResueltoPendiente(idx, codigo, asunto, descripcion, hilo, prioridad, solicitante, perfil,
                        plantilla, ahora, rng, tickets, asignaciones, mensajes, historiales);
                if (notificaciones.size() < 12 && idx % 2 == 0) {
                    agregarNotificacionMem(notificaciones, codigo, asunto, solicitante, perfil.usuario(), director,
                            "TICKET_NUEVO", true, ahora.minusHours(24));
                }
            } else if (i < limEsperandoCliente) {
                int idx = i - limResuelto;
                armarEsperandoPorCliente(idx, codigo, asunto, descripcion, hilo, prioridad, solicitante, perfil,
                        plantilla, ahora, rng, tickets, asignaciones, mensajes, historiales);
                if (notificaciones.size() < 12 && idx % 2 == 0) {
                    agregarNotificacionMem(notificaciones, codigo, asunto, solicitante, perfil.usuario(), director,
                            "TICKET_ASIGNADO", false, ahora.minusHours(8));
                }
            } else if (i < limEsperandoSoporte) {
                int idx = i - limEsperandoCliente;
                armarClienteEsperandoRespuesta(idx, codigo, asunto, descripcion, hilo, prioridad, solicitante, perfil,
                        director, tecnicos, cat1, plantilla, ahora, rng, tickets, asignaciones, mensajes, historiales);
                if (notificaciones.size() < 12) {
                    String tipoNotif = idx < 2 ? "SOLICITUD_ASIGNACION"
                            : (idx % 2 == 0 ? "RESPUESTA_CLIENTE" : "TICKET_NUEVO");
                    agregarNotificacionMem(notificaciones, codigo, asunto, solicitante, perfil.usuario(), director,
                            tipoNotif, false, ahora.minusMinutes(20L + idx * 15L));
                }
            } else {
                armarEnEsperaSinAsignar(i - limEsperandoSoporte, codigo, asunto, descripcion, hilo, prioridad,
                        solicitante, ahora, rng, tickets, mensajes, historiales);
            }
        }

        // Volcado masivo por lotes (mínimos viajes de red)
        persistirTicketsEnLote(tickets);
        persistirTicketCategoriasEnLote(ticketCategorias);
        persistirAsignacionesEnLote(asignaciones);
        persistirMensajesEnLote(mensajes);
        persistirHistorialEnLote(historiales);
        persistirNotificacionesEnLote(notificaciones);
        return cantidad;
    }

    private PerfilTecnico eleccionTecnico(List<PerfilTecnico> tecnicos, int indice, Random rng) {
        int ultimo = tecnicos.size() - 1;
        if (indice % 9 == 0) {
            return tecnicos.get(ultimo);
        }
        int cantidadTecnicos = Math.max(1, ultimo);
        return tecnicos.get((indice + rng.nextInt(2)) % cantidadTecnicos);
    }

    private void armarCerradoAutomatico(int idx, int totalAuto, String codigo, String asunto, String descripcion,
            String hilo, Prioridad prioridad, Usuario solicitante, PerfilTecnico perfil, Usuario director,
            List<PerfilTecnico> tecnicos, PlantillaProblema plantilla, OffsetDateTime ahora, Random rng,
            List<FilaTicket> tickets, List<FilaAsignacion> asignaciones, List<FilaMensaje> mensajes,
            List<FilaHistorial> historiales) {
        int recientes = Math.max(1, totalAuto - 3);
        int diasAtras = (idx < recientes) ? (6 + (idx * 21) / recientes) : (35 + (idx - recientes) * 4);
        OffsetDateTime creacion = ahora.minusDays(diasAtras).minusHours(rng.nextInt(10)).minusMinutes(rng.nextInt(50));
        OffsetDateTime asignacion = creacion.plusMinutes(2 + rng.nextInt(12));

        int slaHoras = prioridad.getSlaHorasResolucion();
        boolean cumpleSla = (idx % 6 != 4);
        double factorMttr = cumpleSla
                ? Math.min(0.92, perfil.factorVelocidadSla() + rng.nextDouble() * 0.22)
                : (1.15 + rng.nextDouble() * 0.45);
        long minutosTrabajo = Math.max(35L, Math.round(slaHoras * 60.0 * factorMttr));
        long minutosFrt = Math.min(minutosTrabajo - 15L,
                Math.max(12L, Math.round((perfil.frtBaseHoras() + rng.nextDouble() * 0.65) * 60.0)));
        long minutosPausa = (idx % 3 == 0) ? 0L : (45L + rng.nextInt(180));

        OffsetDateTime respuesta = asignacion.plusMinutes(minutosFrt);
        OffsetDateTime resuelto = asignacion.plusMinutes(minutosTrabajo + minutosPausa);
        OffsetDateTime cierre = resuelto.plusDays(3).plusMinutes(5 + rng.nextInt(40));
        if (cierre.isAfter(ahora.minusHours(1))) {
            cierre = ahora.minusHours(1).minusMinutes(rng.nextInt(45));
            resuelto = cierre.minusDays(3);
        }

        tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(), asunto,
                descripcion, "CERRADO", hilo, creacion, respuesta, resuelto, cierre, cierre));

        if (idx % 6 == 0 && tecnicos.size() > 2) {
            Usuario tecnicoInicial = tecnicos.get((idx + 2) % (tecnicos.size() - 1)).usuario();
            if (!tecnicoInicial.getCi().equals(perfil.usuario().getCi())) {
                OffsetDateTime asigInicial = creacion.plusMinutes(1);
                agregarAsignacionAutomaticaMem(asignaciones, codigo, tecnicoInicial.getCi(), asigInicial);
                agregarAsignacionDirectaMem(asignaciones, codigo, perfil.usuario().getCi(), director.getCi(),
                        "Reasignación por especialidad en el módulo del curso", asignacion);
                agregarHistorialAperturaMem(historiales, codigo, solicitante, tecnicoInicial, asunto, creacion,
                        asigInicial);
                historiales.add(new FilaHistorial(codigo, "REASIGNACION",
                        nombreDe(director) + " asignó el ticket a " + nombreDe(perfil.usuario()) + " (antes: "
                                + nombreDe(tecnicoInicial) + ")",
                        asignacion));
            } else {
                agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
                agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion,
                        asignacion);
            }
        } else {
            agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
            agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion,
                    asignacion);
        }

        agregarConversacionCompletaMem(mensajes, codigo, solicitante, perfil.usuario(), descripcion, plantilla,
                creacion, respuesta, minutosPausa, resuelto);

        if (idx % 5 == 0) {
            historiales.add(new FilaHistorial(codigo, "RESUELTO",
                    nombreDe(perfil.usuario()) + " cambió el estado de CLIENTE_ESPERANDO_RESPUESTA a RESUELTO",
                    resuelto.minusMinutes(25)));
            historiales.add(new FilaHistorial(codigo, "TICKET_REABIERTO",
                    nombreDe(solicitante)
                            + " respondió por correo; el estado cambió de RESUELTO a CLIENTE_ESPERANDO_RESPUESTA",
                    resuelto.minusMinutes(15)));
        }

        historiales.add(new FilaHistorial(codigo, "RESUELTO",
                nombreDe(perfil.usuario()) + " cambió el estado de CLIENTE_ESPERANDO_RESPUESTA a RESUELTO", resuelto));
        historiales.add(new FilaHistorial(codigo, "CIERRE_AUTOMATICO",
                "El sistema cerró el ticket tras 3 días resuelto sin respuesta del solicitante", cierre));
    }

    private void armarCerradoManual(int idx, int totalManual, String codigo, String asunto, String descripcion,
            String hilo, Prioridad prioridad, Usuario solicitante, PerfilTecnico perfil, Usuario director,
            PlantillaProblema plantilla, OffsetDateTime ahora, Random rng, List<FilaTicket> tickets,
            List<FilaAsignacion> asignaciones, List<FilaMensaje> mensajes, List<FilaHistorial> historiales) {
        int diasAtras = 2 + (idx * 22) / Math.max(1, totalManual);
        OffsetDateTime creacion = ahora.minusDays(diasAtras).minusHours(3 + rng.nextInt(12));
        OffsetDateTime asignacion = creacion.plusMinutes(3 + rng.nextInt(10));

        long minutosFrt = Math.max(15L, Math.round((perfil.frtBaseHoras() + rng.nextDouble() * 0.5) * 60.0));
        OffsetDateTime respuesta = asignacion.plusMinutes(minutosFrt);
        OffsetDateTime resuelto = respuesta.plusMinutes(35L + rng.nextInt(140));
        OffsetDateTime cierre = resuelto.plusHours(1 + rng.nextInt(12));
        if (cierre.isAfter(ahora.minusMinutes(30))) {
            cierre = ahora.minusMinutes(30);
            resuelto = cierre.minusMinutes(25);
        }

        tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(), asunto,
                descripcion, "CERRADO", hilo, creacion, respuesta, resuelto, cierre, cierre));
        agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
        agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion, asignacion);

        agregarMensajeClienteMem(mensajes, codigo, solicitante, descripcion, creacion);
        agregarMensajeSoporteMem(mensajes, codigo, perfil.usuario(), plantilla.respuestaSoporte(), respuesta);
        agregarMensajeSoporteMem(mensajes, codigo, perfil.usuario(), plantilla.solucionFinal(), resuelto);

        int conMotivo = Math.max(1, totalManual - 2);
        if (idx < conMotivo) {
            String motivo = MOTIVOS_CIERRE_MANUAL.get(idx % MOTIVOS_CIERRE_MANUAL.size());
            historiales.add(new FilaHistorial(codigo, "CIERRE",
                    nombreDe(director) + " cerró el ticket. Motivo: " + motivo, cierre));
        } else {
            historiales.add(new FilaHistorial(codigo, "RESUELTO",
                    nombreDe(perfil.usuario()) + " cambió el estado de CLIENTE_ESPERANDO_RESPUESTA a RESUELTO",
                    resuelto));
            historiales.add(new FilaHistorial(codigo, "CIERRE",
                    nombreDe(director) + " cambió el estado de RESUELTO a CERRADO", cierre));
        }
    }

    private void armarResueltoPendiente(int idx, String codigo, String asunto, String descripcion, String hilo,
            Prioridad prioridad, Usuario solicitante, PerfilTecnico perfil, PlantillaProblema plantilla,
            OffsetDateTime ahora, Random rng, List<FilaTicket> tickets, List<FilaAsignacion> asignaciones,
            List<FilaMensaje> mensajes, List<FilaHistorial> historiales) {
        OffsetDateTime resuelto = ahora.minusHours(4L + idx * 5L).minusMinutes(rng.nextInt(45));
        int slaHoras = prioridad.getSlaHorasResolucion();
        boolean cumpleSla = (idx % 5 != 3);
        double factor = cumpleSla
                ? Math.min(0.88, perfil.factorVelocidadSla() + rng.nextDouble() * 0.2)
                : 1.25;
        long minutosTrabajo = Math.max(30L, Math.round(slaHoras * 60.0 * factor));
        long minutosPausa = (idx % 2 == 0) ? (30L + rng.nextInt(90)) : 0L;
        long minutosFrt = Math.min(minutosTrabajo - 12L,
                Math.max(10L, Math.round((perfil.frtBaseHoras() + rng.nextDouble() * 0.4) * 60.0)));

        OffsetDateTime asignacion = resuelto.minusMinutes(minutosTrabajo + minutosPausa);
        OffsetDateTime creacion = asignacion.minusMinutes(3 + rng.nextInt(8));
        OffsetDateTime respuesta = asignacion.plusMinutes(minutosFrt);

        tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(), asunto,
                descripcion, "RESUELTO", hilo, creacion, respuesta, resuelto, null, resuelto));
        agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
        agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion, asignacion);
        agregarConversacionCompletaMem(mensajes, codigo, solicitante, perfil.usuario(), descripcion, plantilla,
                creacion, respuesta, minutosPausa, resuelto);
        historiales.add(new FilaHistorial(codigo, "RESUELTO",
                nombreDe(perfil.usuario()) + " cambió el estado de CLIENTE_ESPERANDO_RESPUESTA a RESUELTO", resuelto));
    }

    private void armarEsperandoPorCliente(int idx, String codigo, String asunto, String descripcion, String hilo,
            Prioridad prioridad, Usuario solicitante, PerfilTecnico perfil, PlantillaProblema plantilla,
            OffsetDateTime ahora, Random rng, List<FilaTicket> tickets, List<FilaAsignacion> asignaciones,
            List<FilaMensaje> mensajes, List<FilaHistorial> historiales) {
        OffsetDateTime creacion = ahora.minusHours(8L + idx * 7L).minusMinutes(rng.nextInt(45));
        OffsetDateTime asignacion = creacion.plusMinutes(3 + rng.nextInt(10));
        long minutosFrt = Math.max(12L, Math.round((perfil.frtBaseHoras() + rng.nextDouble() * 0.5) * 60.0));
        OffsetDateTime respuesta = asignacion.plusMinutes(minutosFrt);
        if (respuesta.isAfter(ahora.minusMinutes(20))) {
            respuesta = ahora.minusMinutes(20);
        }

        tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(), asunto,
                descripcion, "ESPERANDO_POR_CLIENTE", hilo, creacion, respuesta, null, null, respuesta));
        agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
        agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion, asignacion);

        agregarMensajeClienteMem(mensajes, codigo, solicitante, descripcion, creacion);
        agregarMensajeSoporteMem(mensajes, codigo, perfil.usuario(), plantilla.respuestaSoporte(), respuesta);
    }

    private void armarClienteEsperandoRespuesta(int idx, String codigo, String asunto, String descripcion, String hilo,
            Prioridad prioridad, Usuario solicitante, PerfilTecnico perfil, Usuario director,
            List<PerfilTecnico> tecnicos, Categoria cat1, PlantillaProblema plantilla, OffsetDateTime ahora,
            Random rng, List<FilaTicket> tickets, List<FilaAsignacion> asignaciones, List<FilaMensaje> mensajes,
            List<FilaHistorial> historiales) {
        if (idx < 3) {
            boolean enRiesgoSla = (idx < 2);
            long minutosAtras = enRiesgoSla
                    ? Math.round(prioridad.getSlaHorasResolucion() * 60.0 * 0.88)
                    : (35L + idx * 25L);
            OffsetDateTime creacion = ahora.minusMinutes(minutosAtras);
            OffsetDateTime asignacion = creacion.plusMinutes(2);

            tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(),
                    asunto, descripcion, "CLIENTE_ESPERANDO_RESPUESTA", hilo, creacion, null, null, null, asignacion));
            agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
            agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion,
                    asignacion);
            agregarMensajeClienteMem(mensajes, codigo, solicitante, descripcion, creacion);

            if (enRiesgoSla) {
                historiales.add(new FilaHistorial(codigo, idx % 2 == 0 ? "SLA_POR_VENCER" : "SLA_VENCIDO",
                        "Alerta de SLA: el ticket superó el umbral de atención para prioridad "
                                + prioridad.getCodigo(),
                        ahora.minusMinutes(10)));
            }
            if (idx < 2 && tecnicos.size() > 2) {
                Usuario destino = tecnicos.get((idx + 1) % (tecnicos.size() - 1)).usuario();
                if (destino.getCi().equals(perfil.usuario().getCi())) {
                    destino = director;
                }
                OffsetDateTime fechaSol = ahora.minusMinutes(8);
                asignaciones.add(new FilaAsignacion(codigo, "PENDIENTE", "SOLICITUD_TECNICO",
                        "Solicito apoyo especializado en " + cat1.getNombre() + " por carga de tickets urgentes",
                        fechaSol, fechaSol, List.of(
                                new ParticipantePendiente(perfil.usuario().getCi(), "SOLICITANTE", fechaSol),
                                new ParticipantePendiente(destino.getCi(), "TECNICO_ASIGNADO", fechaSol))));
            }
        } else {
            OffsetDateTime creacion = ahora.minusHours(10L + (idx - 3) * 6L);
            OffsetDateTime asignacion = creacion.plusMinutes(4);
            long minutosFrt = Math.max(15L, Math.round(perfil.frtBaseHoras() * 60.0));
            OffsetDateTime respuesta = asignacion.plusMinutes(minutosFrt);
            OffsetDateTime replicaCliente = respuesta.plusMinutes(45L + rng.nextInt(120));
            if (replicaCliente.isAfter(ahora.minusMinutes(12))) {
                replicaCliente = ahora.minusMinutes(12);
            }

            tickets.add(new FilaTicket(codigo, solicitante.getCi(), perfil.usuario().getCi(), prioridad.getCodigo(),
                    asunto, descripcion, "CLIENTE_ESPERANDO_RESPUESTA", hilo, creacion, respuesta, null, null,
                    replicaCliente));
            agregarAsignacionAutomaticaMem(asignaciones, codigo, perfil.usuario().getCi(), asignacion);
            agregarHistorialAperturaMem(historiales, codigo, solicitante, perfil.usuario(), asunto, creacion,
                    asignacion);

            agregarMensajeClienteMem(mensajes, codigo, solicitante, descripcion, creacion);
            agregarMensajeSoporteMem(mensajes, codigo, perfil.usuario(), plantilla.respuestaSoporte(), respuesta);
            agregarMensajeClienteMem(mensajes, codigo, solicitante, plantilla.respuestaCliente(), replicaCliente);

            if (idx % 2 == 0) {
                historiales.add(new FilaHistorial(codigo, "RESUELTO",
                        nombreDe(perfil.usuario()) + " cambió el estado de ESPERANDO_POR_CLIENTE a RESUELTO",
                        replicaCliente.minusMinutes(20)));
                historiales.add(new FilaHistorial(codigo, "TICKET_REABIERTO",
                        nombreDe(solicitante)
                                + " respondió por correo; el estado cambió de RESUELTO a CLIENTE_ESPERANDO_RESPUESTA",
                        replicaCliente));
            } else {
                historiales.add(new FilaHistorial(codigo, "CLIENTE_ESPERANDO_RESPUESTA",
                        nombreDe(solicitante)
                                + " respondió por correo; el estado cambió de ESPERANDO_POR_CLIENTE a CLIENTE_ESPERANDO_RESPUESTA",
                        replicaCliente));
            }
        }
    }

    private void armarEnEsperaSinAsignar(int idx, String codigo, String asunto, String descripcion, String hilo,
            Prioridad prioridad, Usuario solicitante, OffsetDateTime ahora, Random rng, List<FilaTicket> tickets,
            List<FilaMensaje> mensajes, List<FilaHistorial> historiales) {
        OffsetDateTime creacion = ahora.minusMinutes(35L + idx * 65L + rng.nextInt(20));
        tickets.add(new FilaTicket(codigo, solicitante.getCi(), null, prioridad.getCodigo(), asunto, descripcion,
                "EN_ESPERA", hilo, creacion, null, null, null, creacion));
        agregarMensajeClienteMem(mensajes, codigo, solicitante, descripcion, creacion);
        historiales.add(new FilaHistorial(codigo, "CREACION",
                "Ticket " + codigo + " creado; estado EN_ESPERA", creacion));
        historiales.add(new FilaHistorial(codigo, "MENSAJE_INICIAL",
                nombreDe(solicitante) + " describió el problema: " + asunto, creacion.plusSeconds(2)));
    }

    private int generarEInsertarConversacionesBotEnLote(List<Usuario> solicitantes, OffsetDateTime ahora, Random rng) {
        int total = 20; // 12 RESUELTO, 5 ESCALADO y 3 NO_RESUELTO (en curso)
        List<Object> paramsChats = new ArrayList<>(total * 3);
        List<String> estados = new ArrayList<>(total);
        List<OffsetDateTime> inicios = new ArrayList<>(total);
        List<ConversacionDemo> demos = new ArrayList<>(total);

        for (int i = 0; i < total; i++) {
            Usuario usuario = solicitantes.get((i * 3 + rng.nextInt(solicitantes.size())) % solicitantes.size());
            ConversacionDemo demo = CONVERSACIONES_BOT.get(i % CONVERSACIONES_BOT.size());
            String estado;
            OffsetDateTime inicio;
            if (i < 12) {
                estado = "RESUELTO";
                inicio = ahora.minusDays(1 + (i * 25) / 12).minusHours(rng.nextInt(12));
            } else if (i < 17) {
                estado = "ESCALADO";
                inicio = ahora.minusDays(1 + ((i - 12) * 24) / 5).minusHours(rng.nextInt(10));
            } else {
                estado = "NO_RESUELTO";
                inicio = ahora.minusMinutes(8L + (i - 17) * 7L);
            }
            Collections.addAll(paramsChats, usuario.getCi(), estado, inicio);
            estados.add(estado);
            inicios.add(inicio);
            demos.add(demo);
        }

        List<Long> idsChats = consultarMultiInsertIds(
                "INSERT INTO interaccion_bot (usuario_ci, estado, fecha_creacion)", 3, total, paramsChats);

        List<Object> paramsMensajes = new ArrayList<>();
        int filasMensajes = 0;
        for (int i = 0; i < total; i++) {
            Long botId = idsChats.get(i);
            ConversacionDemo demo = demos.get(i);
            OffsetDateTime inicio = inicios.get(i);
            Collections.addAll(paramsMensajes, botId, 1, "USUARIO", demo.pregunta1(), inicio);
            Collections.addAll(paramsMensajes, botId, 2, "BOT", demo.respuestaBot1(), inicio.plusSeconds(4));
            filasMensajes += 2;
            if (!"NO_RESUELTO".equals(estados.get(i))) {
                Collections.addAll(paramsMensajes, botId, 3, "USUARIO", demo.pregunta2(), inicio.plusMinutes(3));
                Collections.addAll(paramsMensajes, botId, 4, "BOT", demo.respuestaBot2(),
                        inicio.plusMinutes(3).plusSeconds(5));
                filasMensajes += 2;
            }
        }
        ejecutarMultiInsert(
                "INSERT INTO interaccion_mensaje (interaccion_bot_id, orden, origen, contenido, fecha_creacion)",
                5, filasMensajes, "", paramsMensajes);
        return total;
    }

    // ---------------------------------------------------------------- acumuladores en memoria

    private void vincularCategoriasMem(List<FilaTicketCategoria> destino, String codigo, Categoria c1, Categoria c2) {
        destino.add(new FilaTicketCategoria(c1.getId(), codigo));
        if (c2 != null) {
            destino.add(new FilaTicketCategoria(c2.getId(), codigo));
        }
    }

    private void agregarAsignacionAutomaticaMem(List<FilaAsignacion> destino, String codigo, String tecnicoCi,
            OffsetDateTime fecha) {
        destino.add(new FilaAsignacion(codigo, "APROBADA", "AUTOMATICA", null, fecha, fecha,
                List.of(new ParticipantePendiente(tecnicoCi, "TECNICO_ASIGNADO", fecha))));
    }

    private void agregarAsignacionDirectaMem(List<FilaAsignacion> destino, String codigo, String tecnicoDestinoCi,
            String directorCi, String motivo, OffsetDateTime fecha) {
        List<ParticipantePendiente> part = new ArrayList<>(2);
        part.add(new ParticipantePendiente(tecnicoDestinoCi, "TECNICO_ASIGNADO", fecha));
        if (!directorCi.equals(tecnicoDestinoCi)) {
            part.add(new ParticipantePendiente(directorCi, "APROBADOR", fecha));
        }
        destino.add(new FilaAsignacion(codigo, "APROBADA", "ASIGNACION_DIRECTA", motivo, fecha, fecha, part));
    }

    private void agregarConversacionCompletaMem(List<FilaMensaje> destino, String codigo, Usuario solicitante,
            Usuario tecnico, String descripcion, PlantillaProblema plantilla, OffsetDateTime creacion,
            OffsetDateTime respuesta, long minutosPausa, OffsetDateTime resuelto) {
        agregarMensajeClienteMem(destino, codigo, solicitante, descripcion, creacion);
        agregarMensajeSoporteMem(destino, codigo, tecnico, plantilla.respuestaSoporte(), respuesta);
        if (minutosPausa > 0 && respuesta.plusMinutes(minutosPausa).isBefore(resuelto)) {
            agregarMensajeClienteMem(destino, codigo, solicitante, plantilla.respuestaCliente(),
                    respuesta.plusMinutes(minutosPausa));
        } else {
            OffsetDateTime confirmacion = respuesta.plusMinutes(2);
            if (confirmacion.isBefore(resuelto)) {
                agregarMensajeClienteMem(destino, codigo, solicitante, plantilla.respuestaCliente(), confirmacion);
            }
        }
        agregarMensajeSoporteMem(destino, codigo, tecnico, plantilla.solucionFinal(), resuelto);
    }

    private void agregarMensajeClienteMem(List<FilaMensaje> destino, String codigo, Usuario cliente, String cuerpo,
            OffsetDateTime fecha) {
        destino.add(new FilaMensaje(codigo, cliente.getCi(), "CLIENTE", "EMAIL", cliente.getCorreo(),
                nombreDe(cliente), cuerpo, fecha));
    }

    private void agregarMensajeSoporteMem(List<FilaMensaje> destino, String codigo, Usuario soporte, String cuerpo,
            OffsetDateTime fecha) {
        destino.add(new FilaMensaje(codigo, soporte.getCi(), "SOPORTE", "WEB", soporte.getCorreo(),
                nombreDe(soporte), cuerpo, fecha));
    }

    private void agregarHistorialAperturaMem(List<FilaHistorial> destino, String codigo, Usuario solicitante,
            Usuario tecnico, String asunto, OffsetDateTime creacion, OffsetDateTime asignacion) {
        destino.add(new FilaHistorial(codigo, "CREACION",
                "Ticket " + codigo + " creado; estado CLIENTE_ESPERANDO_RESPUESTA", creacion));
        destino.add(new FilaHistorial(codigo, "MENSAJE_INICIAL",
                nombreDe(solicitante) + " describió el problema: " + asunto, creacion.plusSeconds(1)));
        destino.add(new FilaHistorial(codigo, "ASIGNACION",
                "Asignado a " + nombreDe(tecnico) + " (asignación automática por carga y especialidad)", asignacion));
    }

    private void agregarNotificacionMem(List<FilaNotificacion> destino, String ticketCodigo, String asunto,
            Usuario solicitante, Usuario tecnico, Usuario director, String tipo, boolean leida, OffsetDateTime fecha) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("ticket", ticketCodigo);
        datos.put("solicitante_ci", solicitante.getCi());
        datos.put("tecnico_asignado_ci", tecnico.getCi());

        String titulo = switch (tipo) {
            case "SOLICITUD_ASIGNACION" -> "Solicitud de asignación del ticket " + ticketCodigo;
            case "RESPUESTA_CLIENTE" -> "Respuesta en el ticket " + ticketCodigo;
            case "TICKET_ASIGNADO" -> "Se te asignó el ticket " + ticketCodigo;
            default -> "Nuevo ticket " + ticketCodigo;
        };
        String mensaje = "Actividad registrada en " + ticketCodigo + " (" + asunto + ") solicitado por "
                + nombreDe(solicitante) + ", asignado a " + nombreDe(tecnico) + ".";

        List<String> destinatarios = director.getCi().equals(tecnico.getCi())
                ? List.of(director.getCi())
                : List.of(director.getCi(), tecnico.getCi());
        destino.add(new FilaNotificacion(tipo, titulo, mensaje, new JSONObject(datos).toString(), fecha,
                destinatarios, leida));
    }

    // ---------------------------------------------------------------- persistencia SQL multi-fila (batch)

    private void persistirTicketsEnLote(List<FilaTicket> tickets) {
        if (tickets.isEmpty()) {
            return;
        }
        List<Object> params = new ArrayList<>(tickets.size() * 13);
        for (FilaTicket t : tickets) {
            Collections.addAll(params, t.codigo(), t.solicitanteCi(), t.tecnicoCi(), t.prioridadCodigo(), t.asunto(),
                    t.descripcion(), t.estado(), t.hilo(), t.creacion(), t.respuesta(), t.resuelto(), t.cierre(),
                    t.actualizacion());
        }
        ejecutarMultiInsert(
                "INSERT INTO ticket (codigo, solicitante_ci, tecnico_asignado_ci, prioridad_codigo, asunto, "
                        + "descripcion, estado, correo_hilo, fecha_creacion, fecha_respuesta, fecha_resuelto, "
                        + "fecha_cierre, fecha_actualizacion)",
                13, tickets.size(), "", params);
    }

    private void persistirTicketCategoriasEnLote(List<FilaTicketCategoria> relaciones) {
        if (relaciones.isEmpty()) {
            return;
        }
        List<Object> params = new ArrayList<>(relaciones.size() * 2);
        for (FilaTicketCategoria r : relaciones) {
            Collections.addAll(params, r.categoriaId(), r.ticketCodigo());
        }
        ejecutarMultiInsert("INSERT INTO ticket_categoria (categoria_id, ticket_codigo)",
                2, relaciones.size(), "", params);
    }

    private void persistirAsignacionesEnLote(List<FilaAsignacion> asignaciones) {
        if (asignaciones.isEmpty()) {
            return;
        }
        List<Object> paramsAsig = new ArrayList<>(asignaciones.size() * 6);
        for (FilaAsignacion a : asignaciones) {
            Collections.addAll(paramsAsig, a.ticketCodigo(), a.estado(), a.tipoOrigen(), a.motivoSolicitud(),
                    a.creacion(), a.actualizacion());
        }
        List<Long> ids = consultarMultiInsertIds(
                "INSERT INTO asignacion (ticket_codigo, estado, tipo_origen, motivo_solicitud, fecha_creacion, fecha_actualizacion)",
                6, asignaciones.size(), paramsAsig);

        List<Object> paramsPart = new ArrayList<>();
        int filasPart = 0;
        for (int i = 0; i < asignaciones.size(); i++) {
            Long id = ids.get(i);
            for (ParticipantePendiente p : asignaciones.get(i).participantes()) {
                Collections.addAll(paramsPart, id, p.usuarioCi(), p.rolParticipacion(), p.fechaAccion());
                filasPart++;
            }
        }
        if (filasPart > 0) {
            ejecutarMultiInsert(
                    "INSERT INTO usuario_asignacion (asignacion_id, usuario_ci, rol_participacion, fecha_accion)",
                    4, filasPart, "", paramsPart);
        }
    }

    private void persistirMensajesEnLote(List<FilaMensaje> mensajes) {
        if (mensajes.isEmpty()) {
            return;
        }
        List<Object> params = new ArrayList<>(mensajes.size() * 8);
        for (FilaMensaje m : mensajes) {
            Collections.addAll(params, m.ticketCodigo(), m.usuarioCi(), m.tipoEmisor(), m.canalOrigen(),
                    m.remitenteCorreo(), m.remitenteNombre(), m.cuerpo(), m.fecha());
        }
        ejecutarMultiInsert(
                "INSERT INTO ticket_mensaje (ticket_codigo, usuario_ci, tipo_emisor, canal_origen, remitente_correo, "
                        + "remitente_nombre, cuerpo_mensaje, fecha_creacion)",
                8, mensajes.size(), "", params);
    }

    private void persistirHistorialEnLote(List<FilaHistorial> historiales) {
        if (historiales.isEmpty()) {
            return;
        }
        List<Object> params = new ArrayList<>(historiales.size() * 5);
        for (FilaHistorial h : historiales) {
            Collections.addAll(params, h.ticketCodigo(), h.tipoEvento(), h.mensaje(), h.fecha(), h.fecha());
        }
        ejecutarMultiInsert(
                "INSERT INTO ticket_historial (ticket_codigo, tipo_evento, mensaje, fecha_creacion, fecha_actualizacion)",
                5, historiales.size(), "", params);
    }

    private void persistirNotificacionesEnLote(List<FilaNotificacion> notificaciones) {
        if (notificaciones.isEmpty()) {
            return;
        }
        StringBuilder sql = new StringBuilder(
                "INSERT INTO notificacion (tipo, titulo, mensaje, datos, fecha_creacion) VALUES ");
        List<Object> params = new ArrayList<>(notificaciones.size() * 5);
        for (int i = 0; i < notificaciones.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append("(?, ?, ?, ?::jsonb, ?)");
            FilaNotificacion n = notificaciones.get(i);
            Collections.addAll(params, n.tipo(), n.titulo(), n.mensaje(), n.datosJson(), n.fecha());
        }
        sql.append(" RETURNING id");
        List<Long> ids = Db.consultar(sql.toString(), fila -> fila.getLong(1), params.toArray());

        List<Object> paramsDest = new ArrayList<>();
        int filasDest = 0;
        for (int i = 0; i < notificaciones.size(); i++) {
            Long id = ids.get(i);
            FilaNotificacion n = notificaciones.get(i);
            OffsetDateTime fechaLeida = n.leida() ? n.fecha().plusMinutes(15) : null;
            for (String ci : n.destinatariosCi()) {
                Collections.addAll(paramsDest, id, ci, n.leida(), fechaLeida);
                filasDest++;
            }
        }
        if (filasDest > 0) {
            ejecutarMultiInsert(
                    "INSERT INTO notificacion_destinatario (notificacion_id, usuario_ci, leida, fecha_leida)",
                    4, filasDest, "", paramsDest);
        }
    }

    private void ejecutarMultiInsert(String cabeceraInsert, int columnasPorFila, int totalFilas, String sufijo,
            List<Object> parametros) {
        String tupla = "(" + String.join(", ", Collections.nCopies(columnasPorFila, "?")) + ")";
        String valores = String.join(", ", Collections.nCopies(totalFilas, tupla));
        String sql = cabeceraInsert + " VALUES " + valores + (sufijo.isEmpty() ? "" : " " + sufijo);
        Db.ejecutar(sql, parametros.toArray());
    }

    private List<Long> consultarMultiInsertIds(String cabeceraInsert, int columnasPorFila, int totalFilas,
            List<Object> parametros) {
        String tupla = "(" + String.join(", ", Collections.nCopies(columnasPorFila, "?")) + ")";
        String valores = String.join(", ", Collections.nCopies(totalFilas, tupla));
        String sql = cabeceraInsert + " VALUES " + valores + " RETURNING id";
        return Db.consultar(sql, fila -> fila.getLong(1), parametros.toArray());
    }

    private static String nombreDe(Usuario u) {
        return (u.getNombre() + " " + (u.getApellido() == null ? "" : u.getApellido())).trim();
    }
}
