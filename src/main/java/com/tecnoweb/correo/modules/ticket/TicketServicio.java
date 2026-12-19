package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.dto.Limites;
import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Asignacion;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Mensaje;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class TicketServicio {
    private static final String[] ENCABEZADO = {"Ticket", "Asunto", "Estado", "Conversación", "Categoría",
        "Fecha resuelto"};
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final List<String> ESTADOS =
            List.of("nuevo", "asignado", "en_proceso", "pendiente", "resuelto", "cerrado");
    private static final String[] ENCABEZADO_LISTA = {"Id", "Asunto", "Estado", "Categoría", "Solicitante", "Técnico",
        "Fecha"};
    private static final String[] ENCABEZADO_MENSAJES = {"Fecha", "Emisor", "Mensaje"};
    private static final String SIN_PERMISO = "No tienes permiso sobre este ticket.";

    private final TicketRepositorio tickets;
    private final ConversacionRepositorio conversaciones;
    private final UsuarioRepositorio usuarios;
    private final AsignacionRepositorio asignaciones;
    private final CategoriaRepositorio categorias;
    private final NotificacionServicio notificaciones;

    public TicketServicio(TicketRepositorio tickets, ConversacionRepositorio conversaciones,
            UsuarioRepositorio usuarios, AsignacionRepositorio asignaciones, CategoriaRepositorio categorias,
            NotificacionServicio notificaciones) {
        this.tickets = tickets;
        this.conversaciones = conversaciones;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
        this.categorias = categorias;
        this.notificaciones = notificaciones;
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(3);
        Optional<String> estado = comando.campo(0, "estado").opcional().texto();
        Optional<Long> categoriaId = comando.campo(1, "categoria_id").opcional().entero();
        Optional<Long> tecnicoId = comando.campo(2, "tecnico_id").opcional().entero();
        Usuario remitente = usuarios.buscarPorCorreo(comando.getRemitente())
                .orElseThrow(() -> new ErrorComando(SIN_PERMISO));
        String rol = remitente.getRol().getNombre();
        if (estado.isPresent() && !ESTADOS.contains(estado.get())) {
            throw new ErrorComando("El estado '" + estado.get() + "' no es válido. Estados válidos: "
                    + String.join(", ", ESTADOS) + ".");
        }
        if (categoriaId.isPresent() && categorias.buscarPorId(categoriaId.get()).isEmpty()) {
            throw new ErrorComando("No se encontró la categoría con id " + categoriaId.get() + ".");
        }
        if (tecnicoId.isPresent()) {
            if (!rol.equals(RolSistema.DIRECTOR.name())) {
                throw new ErrorComando("Solo el Director puede filtrar por técnico.");
            }
            usuarios.buscarPorId(tecnicoId.get())
                    .filter(usuario -> usuario.getRol().getNombre().equals(RolSistema.TECNICO.name()))
                    .orElseThrow(() -> new ErrorComando("El usuario " + tecnicoId.get() + " no es un técnico."));
        }

        List<Ticket> encontrados = tickets.listar();
        Map<Long, Usuario> tecnicoPorTicket = asignaciones.listarActivas().stream()
                .collect(Collectors.toMap(asignacion -> asignacion.getTicket().getId(), Asignacion::getUsuario));
        List<Ticket> visibles = encontrados.stream()
                .filter(ticket -> esVisible(ticket, remitente, tecnicoPorTicket.get(ticket.getId())))
                .filter(ticket -> estado.map(ticket.getEstado()::equals).orElse(true))
                .filter(ticket -> categoriaId.map(id -> ticket.getCategoria() != null
                        && ticket.getCategoria().getId().equals(id)).orElse(true))
                .filter(ticket -> tecnicoId.map(id -> tecnicoPorTicket.containsKey(ticket.getId())
                        && tecnicoPorTicket.get(ticket.getId()).getId().equals(id)).orElse(true))
                .toList();
        return armarListado("Tickets", visibles, tecnicoPorTicket);
    }

    public RespuestaDTO mostrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long ticketId = comando.campo(0, "ticket_id").entero();
        Usuario remitente = usuarios.buscarPorCorreo(comando.getRemitente())
                .orElseThrow(() -> new ErrorComando(SIN_PERMISO));
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        List<Asignacion> historial = asignaciones.listarPorTicket(ticketId);
        Usuario tecnicoActivo = historial.stream()
                .filter(asignacion -> asignacion.getEstado().equals("activa"))
                .map(Asignacion::getUsuario)
                .findFirst()
                .orElse(null);
        if (!esVisible(ticket, remitente, tecnicoActivo)) {
            throw new ErrorComando(SIN_PERMISO);
        }
        List<Mensaje> mensajes = conversaciones.listarMensajes(ticket.getConversacion().getId());
        return armarDetalle(ticket, historial, mensajes);
    }

    public RespuestaDTO crear(ComandoDTO comando) {
        comando.verificarCantidad(3);
        long conversacionId = comando.campo(0, "conversacion_id").entero();
        String asunto = comando.campo(1, "asunto").texto(Limites.ASUNTO_MIN, Limites.ASUNTO_MAX);
        String descripcion = comando.campo(2, "descripcion").texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        String remitente = comando.getRemitente();
        Conversacion conversacion = conversaciones.buscarPorId(conversacionId)
                .filter(candidata -> candidata.getCorreoRemitente().equalsIgnoreCase(remitente))
                .orElseThrow(() -> new ErrorComando("No se encontró la conversación " + conversacionId + "."));
        if (conversacion.getEstado().equals("escalada")) {
            throw new ErrorComando("La conversación ya tiene un ticket.");
        }
        if (conversacion.getEstado().equals("resuelta")) {
            throw new ErrorComando("La conversación ya fue marcada como resuelta y no puede escalarse.");
        }
        Usuario solicitante = usuarios.buscarPorCorreo(remitente).orElseThrow(() -> new ErrorComando(
                "Solo los docentes y estudiantes registrados pueden crear tickets. "
                        + "Si no tienes cuenta usa REGISTRAR_SOLICITANTE[...]."));

        Ticket ticket = new Ticket();
        ticket.setConversacion(conversacion);
        ticket.setSolicitante(solicitante);
        ticket.setAsunto(asunto);
        ticket.setDescripcion(descripcion);
        ticket.setEstado("nuevo");
        tickets.crear(ticket);
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_CREADO, "");
        return armarRespuesta("Ticket Creado", List.of(ticket));
    }

    public RespuestaDTO responder(ComandoDTO comando) {
        comando.verificarCantidad(2);
        long ticketId = comando.campo(0, "ticket_id").entero();
        String texto = comando.campo(1, "texto").texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (ticket.getEstado().equals("resuelto") || ticket.getEstado().equals("cerrado")) {
            throw new ErrorComando("El ticket está " + ticket.getEstado() + " y no admite respuestas.");
        }
        Usuario remitente = usuarios.buscarPorCorreo(comando.getRemitente())
                .orElseThrow(() -> new ErrorComando(SIN_PERMISO));
        String emisor = remitente.getRol().getNombre().toLowerCase(Locale.ROOT);
        boolean esTecnico = remitente.getRol().getNombre().equals(RolSistema.TECNICO.name());
        if (esTecnico && ticket.getEstado().equals("nuevo")) {
            throw new ErrorComando("El ticket aún no tiene técnico asignado.");
        }
        boolean autorizado = esTecnico
                ? asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())
                : ticket.getSolicitante().getId().equals(remitente.getId());
        if (!autorizado) {
            throw new ErrorComando(SIN_PERMISO);
        }

        tickets.registrarRespuesta(ticketId, emisor, texto);
        ticket.setEstado(esTecnico ? "pendiente" : "en_proceso");
        notificaciones.notificar(ticket,
                esTecnico ? NotificacionServicio.RESPUESTA_TECNICO : NotificacionServicio.RESPUESTA_SOLICITANTE,
                texto);
        return armarRespuesta("Respuesta Enviada", List.of(ticket));
    }

    public RespuestaDTO clasificar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        long ticketId = comando.campo(0, "ticket_id").entero();
        long categoriaId = comando.campo(1, "categoria_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (ticket.getEstado().equals("cerrado")) {
            throw new ErrorComando("El ticket está cerrado y no admite cambios.");
        }
        Categoria categoria = categorias.buscarPorId(categoriaId)
                .orElseThrow(() -> new ErrorComando("No se encontró la categoría con id " + categoriaId + "."));
        if (!categoria.isActivo()) {
            throw new ErrorComando("La categoría '" + categoria.getNombre() + "' está inactiva.");
        }

        tickets.clasificar(ticketId, categoriaId);
        ticket.setCategoria(categoria);
        return armarRespuesta("Ticket Clasificado", List.of(ticket));
    }

    public RespuestaDTO resolver(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long ticketId = comando.campo(0, "ticket_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (!List.of("asignado", "en_proceso", "pendiente").contains(ticket.getEstado())) {
            throw new ErrorComando("Solo se puede resolver un ticket asignado, en proceso o pendiente.");
        }

        tickets.resolver(ticketId);
        ticket.setEstado("resuelto");
        ticket.setFechaResuelto(LocalDateTime.now());
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_RESUELTO, "");
        return armarRespuesta("Ticket Resuelto", List.of(ticket));
    }

    public RespuestaDTO cerrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long ticketId = comando.campo(0, "ticket_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!ticket.getSolicitante().getCorreo().equalsIgnoreCase(comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (!ticket.getEstado().equals("resuelto")) {
            throw new ErrorComando("Solo se puede cerrar un ticket resuelto.");
        }

        tickets.cerrar(ticketId);
        ticket.setEstado("cerrado");
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_CERRADO, "");
        return armarRespuesta("Ticket Cerrado", List.of(ticket));
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Ticket> tickets) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Ticket ticket : tickets) {
            filas.add(new String[] {
                    String.valueOf(ticket.getId()),
                    ticket.getAsunto(),
                    ticket.getEstado(),
                    String.valueOf(ticket.getConversacion().getId()),
                    ticket.getCategoria() == null ? "" : ticket.getCategoria().getNombre(),
                    ticket.getFechaResuelto() == null ? "" : ticket.getFechaResuelto().format(FORMATO_FECHA)
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }

    private static boolean esVisible(Ticket ticket, Usuario remitente, Usuario tecnicoActivo) {
        String rol = remitente.getRol().getNombre();
        if (rol.equals(RolSistema.DIRECTOR.name())) {
            return true;
        }
        if (rol.equals(RolSistema.TECNICO.name())) {
            return tecnicoActivo != null && tecnicoActivo.getId().equals(remitente.getId());
        }
        return ticket.getSolicitante().getId().equals(remitente.getId());
    }

    private static RespuestaDTO armarListado(String titulo, List<Ticket> lista, Map<Long, Usuario> tecnicos) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_LISTA);
        for (Ticket ticket : lista) {
            Usuario tecnico = tecnicos.get(ticket.getId());
            filas.add(new String[] {
                    String.valueOf(ticket.getId()),
                    ticket.getAsunto(),
                    ticket.getEstado(),
                    ticket.getCategoria() == null ? "" : ticket.getCategoria().getNombre(),
                    nombreCompleto(ticket.getSolicitante()),
                    tecnico == null ? "" : nombreCompleto(tecnico),
                    ticket.getFechaCreacion().format(FORMATO_FECHA)
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }

    private static RespuestaDTO armarDetalle(Ticket ticket, List<Asignacion> historial, List<Mensaje> mensajes) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_MENSAJES);
        for (Mensaje mensaje : mensajes) {
            filas.add(new String[] {
                    mensaje.getFechaCreacion().format(FORMATO_FECHA), mensaje.getEmisor(), mensaje.getContenido()
            });
        }
        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Asunto", ticket.getAsunto());
        resumen.put("Descripción", ticket.getDescripcion());
        resumen.put("Estado", ticket.getEstado());
        resumen.put("Categoría", ticket.getCategoria() == null ? "" : ticket.getCategoria().getNombre());
        resumen.put("Solicitante", nombreCompleto(ticket.getSolicitante()));
        resumen.put("Fecha", ticket.getFechaCreacion().format(FORMATO_FECHA));
        resumen.put("Fecha resuelto",
                ticket.getFechaResuelto() == null ? "" : ticket.getFechaResuelto().format(FORMATO_FECHA));
        int numero = 1;
        for (Asignacion asignacion : historial) {
            resumen.put("Asignación " + numero++, nombreCompleto(asignacion.getUsuario()) + " - "
                    + asignacion.getEstado() + " - " + asignacion.getFechaCreacion().format(FORMATO_FECHA));
        }
        RespuestaDTO respuesta = new RespuestaDTO("Ticket " + ticket.getId(), filas.toArray(new String[0][]), null);
        respuesta.setCamposResumen(resumen);
        return respuesta;
    }

    private static String nombreCompleto(Usuario usuario) {
        return usuario.getNombre() + " " + usuario.getApellido();
    }
}
