package com.tecnoweb.correo.modules.ticket;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.adjuntos.ArchivoAdjunto;
import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.ContextoDeCorreo;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.TicketHistorial;
import com.tecnoweb.correo.core.models.TicketMensaje;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class TicketControlador {
    private static final String FORMATO_CODIGO = "^TCK-\\d{7}$";
    private static final String MENSAJE_CODIGO = "debe tener la forma TCK- seguido de 7 dígitos, por ejemplo TCK-0000105";
    private static final String ESTADOS = "^(EN_ESPERA|CLIENTE_ESPERANDO_RESPUESTA|ESPERANDO_POR_CLIENTE|RESUELTO|CERRADO)$";
    private static final String MENSAJE_ESTADOS = "debe ser EN_ESPERA, CLIENTE_ESPERANDO_RESPUESTA, "
            + "ESPERANDO_POR_CLIENTE, RESUELTO o CERRADO";
    private static final int ASUNTO_MIN = 3;
    private static final int ASUNTO_MAX = 200;
    private static final int DESCRIPCION_MAX = 20_000;
    private static final int MOTIVO_MAX = 500;
    private static final int ASUNTO_EN_TABLA = 50;

    private record Evento(OffsetDateTime fecha, String tipo, String detalle) {
    }

    private final TicketServicio servicio;

    public TicketControlador(TicketServicio servicio) {
        this.servicio = servicio;
    }

    // ---------------------------------------------------------------- apertura (solicitante)

    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("asunto", "prioridad_codigo", "categoria_ids");
        Validador v = new Validador(comando::valor);
        String asunto = v.campo("asunto").texto().requerido().minCaracteres(ASUNTO_MIN).maxCaracteres(ASUNTO_MAX)
                .valor();
        String prioridad = v.campo("prioridad_codigo").texto().requerido().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .valor();
        List<Long> categorias = v.campo("categoria_ids").listaDeNumeros().requerido().valor();
        v.verificar();
        if (categorias.isEmpty()) {
            throw new ErrorValidacion(Map.of("categoria_ids", "debe traer al menos una categoría"));
        }
        ContextoDeCorreo contexto = ContextoDeCorreo.actual()
                .orElseThrow(() -> new IllegalStateException("INSERT_TICKET necesita el correo que lo trajo"));
        String descripcion = contexto.cuerpo().trim();
        if (descripcion.isEmpty()) {
            throw new ErrorValidacion(Map.of("cuerpo del correo", "es obligatorio"));
        }
        if (descripcion.length() > DESCRIPCION_MAX) {
            throw new ErrorValidacion(Map.of("cuerpo del correo", "no puede pasar de " + DESCRIPCION_MAX + " caracteres"));
        }
        TicketServicio.TicketAbierto abierto = servicio.abrir(correoRemitente, asunto, prioridad,
                new ArrayList<>(new LinkedHashSet<>(categorias)), descripcion, contexto.adjuntos());
        Ticket ticket = abierto.ticket();
        // El correo con el estado del ticket es el primero de su hilo: lleva el asunto del ticket, no el del comando.
        contexto.iniciarHilo(abierto.idMensaje(), "[" + ticket.getCodigo() + "] " + ticket.getAsunto());

        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Código", ticket.getCodigo());
        campos.put("Estado", ticket.getEstado());
        campos.put("Asunto", ticket.getAsunto());
        campos.put("Prioridad", ticket.getPrioridad().getNombre() + " (" + ticket.getPrioridadCodigo() + ")");
        campos.put("Categorías", nombres(abierto.categorias()));
        campos.put("Lo atiende", nombreDe(abierto.atiende()));
        campos.put("Adjuntos guardados", String.valueOf(abierto.adjuntos()));
        campos.put("Creado", fecha(ticket.getFechaCreacion()));
        return new Respuesta.Detalle("Ticket " + ticket.getCodigo() + " Creado", campos);
    }

    // ---------------------------------------------------------------- consulta (director y técnico)

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("estado", "prioridad_codigo", "categoria_id", "tecnico_ci", "solicitante_ci",
                "desde", "hasta", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        String estado = v.campo("estado").texto().patron(ESTADOS, MENSAJE_ESTADOS).valor();
        String prioridad = v.campo("prioridad_codigo").texto().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .valor();
        Long categoriaId = v.campo("categoria_id").numero().minimo(1).valor();
        String tecnico = v.campo("tecnico_ci").texto().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        String solicitante = v.campo("solicitante_ci").texto().minCaracteres(Usuario.CI_MIN)
                .maxCaracteres(Usuario.CI_MAX).valor();
        LocalDate desde = v.campo("desde").fecha().valor();
        LocalDate hasta = v.campo("hasta").fecha().valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ErrorValidacion(Map.of("desde", "no puede ser posterior a 'hasta'"));
        }
        Pagina<Ticket> pagina = servicio.listar(
                new Ticket.Filtro(estado, prioridad, categoriaId, tecnico, solicitante, desde, hasta), paginacion);
        List<List<String>> filas = pagina.registros().stream()
                .map(t -> List.of(t.getCodigo(), recortar(t.getAsunto(), ASUNTO_EN_TABLA), t.getEstado(),
                        t.getPrioridadCodigo(), t.getTecnicoAsignado() == null ? "—" : nombreDe(t.getTecnicoAsignado()),
                        nombreDe(t.getSolicitante()), fecha(t.getFechaCreacion())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Tickets"),
                List.of("Código", "Asunto", "Estado", "Prioridad", "Técnico", "Solicitante", "Creado"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo");
        TicketServicio.VistaDeTicket vista = servicio.ver(leerCodigo(comando));
        Ticket ticket = vista.ticket();

        Map<String, String> ficha = new LinkedHashMap<>();
        ficha.put("Código", ticket.getCodigo());
        ficha.put("Asunto", ticket.getAsunto());
        ficha.put("Estado", ticket.getEstado());
        ficha.put("Prioridad", vista.prioridad() == null ? ticket.getPrioridadCodigo()
                : vista.prioridad().getNombre() + " (" + vista.prioridad().getCodigo() + ")");
        ficha.put("SLA restante", slaRestante(ticket, vista.prioridad()));
        ficha.put("Categorías", nombres(vista.categorias()));
        ficha.put("Solicitante", nombreConCi(ticket.getSolicitante()));
        ficha.put("Técnico asignado", ticket.getTecnicoAsignado() == null ? "—"
                : nombreConCi(ticket.getTecnicoAsignado()));
        ficha.put("Descripción", ticket.getDescripcion());
        ficha.put("Creado", fecha(ticket.getFechaCreacion()));
        ficha.put("Resuelto", fecha(ticket.getFechaResuelto()));
        ficha.put("Cerrado", fecha(ticket.getFechaCierre()));

        List<List<String>> filas = lineaDeTiempo(vista).stream()
                .map(e -> List.of(fecha(e.fecha()), e.tipo(), e.detalle())).toList();
        return new Respuesta.Compuesta("Ticket " + ticket.getCodigo(), List.of(
                new Respuesta.Detalle("Ticket " + ticket.getCodigo(), ficha),
                new Respuesta.Tabla("Línea de tiempo", List.of("Fecha", "Evento", "Detalle"), filas)));
    }

    /** Responde con el archivo adjunto en el mismo correo; cada correo lleva un solo archivo. */
    public Respuesta verAdjunto(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        TicketServicio.AdjuntoParaEnviar adjunto = servicio.prepararAdjunto(id);
        ContextoDeCorreo.actual()
                .orElseThrow(() -> new IllegalStateException("VIEW_ADJUNTO necesita el correo que lo trajo"))
                .adjuntarALaRespuesta(new ArchivoAdjunto(adjunto.adjunto().getNombreOriginal(), adjunto.ruta()));
        return new Respuesta.Mensaje("Adjunto " + id, "Te envío en este correo el archivo '"
                + adjunto.adjunto().getNombreOriginal() + "' del ticket " + adjunto.ticketCodigo() + ".");
    }

    // ---------------------------------------------------------------- respuesta del equipo

    /** El mensaje es el cuerpo del correo y sus archivos son los adjuntos; se envían al solicitante en el hilo. */
    public Respuesta insertarMensaje(Comando comando, String correoRemitente) {
        comando.verificarParametros("ticket_codigo");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("ticket_codigo").texto().requerido().patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        v.verificar();
        ContextoDeCorreo contexto = ContextoDeCorreo.actual()
                .orElseThrow(() -> new IllegalStateException("INSERT_TICKET_MENSAJE necesita el correo que lo trajo"));
        String cuerpo = contexto.cuerpo().trim();
        if (cuerpo.isEmpty()) {
            throw new ErrorValidacion(Map.of("cuerpo del correo", "es obligatorio"));
        }
        if (cuerpo.length() > DESCRIPCION_MAX) {
            throw new ErrorValidacion(Map.of("cuerpo del correo", "no puede pasar de " + DESCRIPCION_MAX + " caracteres"));
        }
        Usuario autor = servicio.remitente(correoRemitente);
        String soloSusTickets = servicio.esTecnico(autor) ? autor.getCi() : null;
        TicketServicio.MensajeEnviado enviado = servicio.responderAlSolicitante(codigo, cuerpo, contexto.adjuntos(),
                autor, soloSusTickets);

        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Ticket", codigo);
        campos.put("Enviado a", nombreConCi(enviado.solicitante()) + " <" + enviado.solicitante().getCorreo() + ">");
        campos.put("Archivos adjuntos", String.valueOf(enviado.archivos()));
        campos.put("Hilo", enviado.hiloNuevo() ? "Nuevo: el ticket no tenía hilo y se creó con este correo"
                : "Existente: respondido dentro del hilo del ticket");
        campos.put("Envío", describirEnvio(enviado.envio()));
        return new Respuesta.Detalle("Respuesta Enviada al Ticket " + codigo, campos);
    }

    private String describirEnvio(ResultadoEnvio envio) {
        return switch (envio.estado()) {
            case EXITO -> "Enviado";
            case ERROR_TRANSITORIO -> "No salió todavía; se reintenta automáticamente (" + envio.mensajeError() + ")";
            case ERROR_PERMANENTE -> "No se pudo enviar: " + envio.mensajeError()
                    + ". El mensaje quedó guardado en el ticket";
        };
    }

    // ---------------------------------------------------------------- cambios

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo", "descripcion", "estado");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        String descripcion = v.campo("descripcion").texto().minCaracteres(1).maxCaracteres(DESCRIPCION_MAX).valor();
        String estado = v.campo("estado").texto().patron(ESTADOS, MENSAJE_ESTADOS).valor();
        v.verificar();
        if (descripcion == null && estado == null) {
            throw new ErrorValidacion(Map.of("descripcion", "o 'estado' es obligatorio: no enviaste ningún cambio"));
        }
        Usuario actor = servicio.remitente(correoRemitente);
        String soloSusTickets = servicio.esTecnico(actor) ? actor.getCi() : null;
        Ticket ticket = servicio.actualizar(codigo, descripcion == null ? null : descripcion.trim(), estado, actor,
                soloSusTickets);
        return detalleBreve("Ticket " + codigo + " Actualizado", ticket);
    }

    public Respuesta cerrar(Comando comando, String correoRemitente) {
        comando.verificarParametros("codigo", "motivo");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        String motivo = v.campo("motivo").texto().requerido().minCaracteres(3).maxCaracteres(MOTIVO_MAX).valor();
        v.verificar();
        Ticket ticket = servicio.cerrar(codigo, motivo, servicio.remitente(correoRemitente));
        return detalleBreve("Ticket " + codigo + " Cerrado", ticket);
    }

    // ---------------------------------------------------------------- formato

    private String leerCodigo(Comando comando) {
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("codigo").texto().requerido().patron(FORMATO_CODIGO, MENSAJE_CODIGO).valor();
        v.verificar();
        return codigo;
    }

    private Respuesta detalleBreve(String titulo, Ticket ticket) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Código", ticket.getCodigo());
        campos.put("Asunto", ticket.getAsunto());
        campos.put("Estado", ticket.getEstado());
        campos.put("Descripción", ticket.getDescripcion());
        campos.put("Resuelto", fecha(ticket.getFechaResuelto()));
        campos.put("Cerrado", fecha(ticket.getFechaCierre()));
        campos.put("Actualizado", fecha(ticket.getFechaActualizacion()));
        return new Respuesta.Detalle(titulo, campos);
    }

    /** Mensajes (con sus adjuntos) e historial en una sola lista ordenada por fecha. */
    private List<Evento> lineaDeTiempo(TicketServicio.VistaDeTicket vista) {
        List<Evento> eventos = new ArrayList<>();
        for (TicketMensaje mensaje : vista.mensajes()) {
            String adjuntos = vista.adjuntos().stream()
                    .filter(a -> a.mensajeId().equals(mensaje.getId()))
                    .map(a -> "  [Adjunto #" + a.id() + ": " + a.nombre() + " (" + tamano(a.tamanoBytes()) + ")]")
                    .collect(Collectors.joining());
            String autor = vacioSiNulo(mensaje.getRemitenteNombre()).isBlank() ? mensaje.getRemitenteCorreo()
                    : mensaje.getRemitenteNombre();
            eventos.add(new Evento(mensaje.getFechaCreacion(), "MENSAJE " + mensaje.getTipoEmisor(),
                    autor + ": " + mensaje.getCuerpoMensaje() + adjuntos));
        }
        for (TicketHistorial evento : vista.historial()) {
            eventos.add(new Evento(evento.getFechaCreacion(), evento.getTipoEvento(), vacioSiNulo(evento.getMensaje())));
        }
        eventos.sort(Comparator.comparing(Evento::fecha));
        return eventos;
    }

    private String slaRestante(Ticket ticket, Prioridad prioridad) {
        if (prioridad == null || ticket.getFechaCreacion() == null) {
            return "—";
        }
        if ("RESUELTO".equals(ticket.getEstado()) || "CERRADO".equals(ticket.getEstado())) {
            return "No aplica (ticket " + ticket.getEstado() + ")";
        }
        Duration restante = Duration.between(OffsetDateTime.now(),
                ticket.getFechaCreacion().plusHours(prioridad.getSlaHorasResolucion()));
        return restante.isNegative() ? "Vencido hace " + duracion(restante.negated())
                : duracion(restante) + " restantes";
    }

    private String duracion(Duration duracion) {
        return duracion.toHours() + " h " + duracion.toMinutesPart() + " min";
    }

    private String tamano(Long bytes) {
        if (bytes == null) {
            return "tamaño desconocido";
        }
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return (bytes / 1024) + " KB";
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private String nombres(List<Categoria> categorias) {
        return categorias.stream().map(Categoria::getNombre).collect(Collectors.joining(", "));
    }

    private String nombreDe(Usuario usuario) {
        return usuario == null ? "—" : (usuario.getNombre() + " " + vacioSiNulo(usuario.getApellido())).trim();
    }

    private String nombreConCi(Usuario usuario) {
        return usuario == null ? "—" : nombreDe(usuario) + " (CI " + usuario.getCi() + ")";
    }
}
