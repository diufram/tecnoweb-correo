package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.adjuntos.AdjuntoRecibido;
import com.tecnoweb.correo.core.adjuntos.ArchivoAdjunto;
import com.tecnoweb.correo.core.adjuntos.AlmacenDeAdjuntos;
import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.email.CorreoSaliente;
import com.tecnoweb.correo.core.email.EnviadorDeCorreo;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.InteraccionBot;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.TicketAdjuntos;
import com.tecnoweb.correo.core.models.TicketCategoria;
import com.tecnoweb.correo.core.models.TicketHistorial;
import com.tecnoweb.correo.core.models.TicketMensaje;
import com.tecnoweb.correo.core.models.Asignacion;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioAsignacion;
import com.tecnoweb.correo.core.notificaciones.Notificaciones;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.utils.PlantillaHtml;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class TicketServicio {
    static final String CLIENTE_ESPERANDO_RESPUESTA = "CLIENTE_ESPERANDO_RESPUESTA";
    static final String ESPERANDO_POR_CLIENTE = "ESPERANDO_POR_CLIENTE";
    static final String EVENTO_CIERRE = "CIERRE";
    static final String RESUELTO = "RESUELTO";
    static final String CERRADO = "CERRADO";
    private static final int EXTRACTO_EN_NOTIFICACION = 200;
    private static final int EXTRACTO_EN_AVISO = 3000;

    public record TicketAbierto(Ticket ticket, Usuario atiende, String detalleDeAsignacion, List<Categoria> categorias,
            int adjuntos, String idMensaje) {
    }

    public record AdjuntoVisible(Long id, Long mensajeId, String nombre, Long tamanoBytes) {
    }

    public record VistaDeTicket(Ticket ticket, Prioridad prioridad, List<Categoria> categorias,
            List<TicketMensaje> mensajes, List<AdjuntoVisible> adjuntos, List<TicketHistorial> historial) {
    }

    public record RespuestaGuardada(Ticket ticket, boolean ticketCerrado) {
    }

    private record AvisoDeRespuesta(Ticket ticket, Usuario usuario, String correo, String quien, String texto,
            boolean reabre, List<TicketAdjuntos> adjuntos, List<Usuario> destinatarios) {
    }

    private record ResultadoDeRespuesta(RespuestaGuardada guardada, AvisoDeRespuesta aviso) {
    }

    public record AdjuntoParaEnviar(TicketAdjuntos adjunto, String ticketCodigo, Path ruta) {
    }

    public record MensajeEnviado(Ticket ticket, Usuario solicitante, int archivos, boolean hiloNuevo,
            ResultadoEnvio envio) {
    }

    private record MensajeGuardado(Ticket ticket, boolean hiloNuevo) {
    }

    private final AlmacenDeAdjuntos almacen;
    private final String dominioDeMensajes;
    private final EnviadorDeCorreo enviador;
    private final PlantillaHtml plantilla;
    private final AsignadorAutomatico asignador = new AsignadorAutomatico();

    public TicketServicio(AlmacenDeAdjuntos almacen, String dominioDeMensajes, EnviadorDeCorreo enviador,
            PlantillaHtml plantilla) {
        this.almacen = almacen;
        this.dominioDeMensajes = dominioDeMensajes;
        this.enviador = enviador;
        this.plantilla = plantilla;
    }

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo).orElseThrow(ErrorPermiso::new);
    }

    // ---------------------------------------------------------------- apertura

    /**
     * Abre el ticket ya asignado: guarda el ticket, sus categorías, la asignación, el primer mensaje del solicitante
     * con sus adjuntos y el historial, y avisa a quienes deben enterarse. Todo en una transacción; si falla, los
     * archivos que ya se habían escrito en disco se borran.
     */
    public TicketAbierto abrir(String correoSolicitante, String asunto, String prioridadCodigo, List<Long> categoriaIds,
            String descripcion, List<AdjuntoRecibido> adjuntos) {
        Usuario solicitante = Usuario.buscarPorCorreo(correoSolicitante).orElseThrow(ErrorPermiso::new);
        if (!solicitante.isActivo() || solicitante.getRol().isEsInterno()) {
            throw new ErrorPermiso();
        }
        Prioridad prioridad = validarPrioridad(prioridadCodigo);
        List<Categoria> categorias = validarCategorias(categoriaIds);
        exigirAdjuntosAdmitidos(adjuntos);

        List<AlmacenDeAdjuntos.Guardado> guardados = new ArrayList<>();
        try {
            for (AdjuntoRecibido adjunto : adjuntos) {
                guardados.add(almacen.guardar(adjunto));
            }
            return Db.transaccion(() -> abrirEnTransaccion(solicitante, asunto, prioridad, categorias, descripcion,
                    guardados));
        } catch (RuntimeException ex) {
            almacen.eliminar(guardados);
            throw ex;
        }
    }

    private TicketAbierto abrirEnTransaccion(Usuario solicitante, String asunto, Prioridad prioridad,
            List<Categoria> categorias, String descripcion, List<AlmacenDeAdjuntos.Guardado> guardados) {
        AsignadorAutomatico.Eleccion eleccion = asignador.elegir(prioridad,
                categorias.stream().map(Categoria::getId).toList());
        String idMensaje = "<" + UUID.randomUUID() + "@" + dominioDeMensajes + ">";

        Ticket nuevo = new Ticket();
        nuevo.setCodigo(Ticket.siguienteCodigo());
        nuevo.setSolicitante(solicitante);
        nuevo.setTecnicoAsignadoCi(eleccion.usuario().getCi());
        nuevo.setPrioridadCodigo(prioridad.getCodigo());
        nuevo.setAsunto(asunto);
        nuevo.setDescripcion(descripcion);
        nuevo.setEstado(CLIENTE_ESPERANDO_RESPUESTA);
        nuevo.setCorreoHilo(idMensaje);
        Ticket ticket = nuevo.crear();

        for (Categoria categoria : categorias) {
            TicketCategoria relacion = new TicketCategoria();
            relacion.setTicketCodigo(ticket.getCodigo());
            relacion.setCategoriaId(categoria.getId());
            relacion.crear();
        }
        registrarAsignacionAutomatica(ticket, eleccion.usuario());

        TicketMensaje primerMensaje = new TicketMensaje();
        primerMensaje.setTicketCodigo(ticket.getCodigo());
        primerMensaje.setUsuarioCi(solicitante.getCi());
        primerMensaje.setTipoEmisor("CLIENTE");
        primerMensaje.setCanalOrigen("EMAIL");
        primerMensaje.setRemitenteCorreo(solicitante.getCorreo());
        primerMensaje.setRemitenteNombre(nombreDe(solicitante));
        primerMensaje.setCuerpoMensaje(descripcion);
        TicketMensaje mensaje = primerMensaje.crear();
        for (AlmacenDeAdjuntos.Guardado guardado : guardados) {
            TicketAdjuntos adjunto = new TicketAdjuntos();
            adjunto.setTicketMensajeId(mensaje.getId());
            adjunto.setNombreOriginal(guardado.nombreOriginal());
            adjunto.setExtension(guardado.extension());
            adjunto.setNombreAlmacenado(guardado.nombreAlmacenado());
            adjunto.setRutaAlmacenado(guardado.ruta().toString());
            adjunto.crear();
        }

        registrar(ticket.getCodigo(), "CREACION",
                "Ticket " + ticket.getCodigo() + " creado; estado " + CLIENTE_ESPERANDO_RESPUESTA);
        registrar(ticket.getCodigo(), "MENSAJE_INICIAL", nombreDe(solicitante)
                + " describió el problema: " + asunto + adjuntosEnTexto(guardados.size()));
        registrar(ticket.getCodigo(), "ASIGNACION", "Asignado a " + nombreDe(eleccion.usuario()) + " ("
                + eleccion.detalle() + ")");

        escalarChatAbierto(solicitante.getCi());
        notificarApertura(ticket, solicitante, eleccion.usuario());
        return new TicketAbierto(ticket, eleccion.usuario(), eleccion.detalle(), categorias, guardados.size(), idMensaje);
    }

    private void registrarAsignacionAutomatica(Ticket ticket, Usuario tecnico) {
        Asignacion asignacion = new Asignacion();
        asignacion.setTicketCodigo(ticket.getCodigo());
        asignacion.setEstado("APROBADA");
        asignacion.setTipoOrigen("AUTOMATICA");
        Asignacion creada = asignacion.crear();
        UsuarioAsignacion participante = new UsuarioAsignacion();
        participante.setAsignacionId(creada.getId());
        participante.setUsuarioCi(tecnico.getCi());
        participante.setRolParticipacion("TECNICO_ASIGNADO");
        participante.crear();
    }

    /**
     * Si la última conversación del solicitante con el bot está NO_RESUELTO, pasa a ESCALADO: ya pidió ayuda humana.
     * Si no tiene conversaciones o la última ya está RESUELTO o ESCALADO, no se toca nada: un ticket se puede abrir
     * sin haber chateado antes.
     */
    private void escalarChatAbierto(String ci) {
        InteraccionBot.buscarUltimaDeUsuario(ci)
                .flatMap(ultima -> InteraccionBot.bloquearPorId(ultima.getId()))
                .filter(chat -> "NO_RESUELTO".equals(chat.getEstado()))
                .ifPresent(chat -> {
                    chat.setEstado("ESCALADO");
                    chat.actualizar();
                });
    }

    private void notificarApertura(Ticket ticket, Usuario solicitante, Usuario asignado) {
        Set<String> destinatarios = new LinkedHashSet<>();
        Usuario.listarActivosPorRol(RolSistema.DIRECTOR.getCodigo()).forEach(d -> destinatarios.add(d.getCi()));
        destinatarios.add(asignado.getCi());
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("ticket", ticket.getCodigo());
        datos.put("solicitante_ci", solicitante.getCi());
        datos.put("tecnico_asignado_ci", asignado.getCi());
        datos.put("prioridad", ticket.getPrioridadCodigo());
        Notificaciones.guardar("TICKET_NUEVO", "Nuevo ticket " + ticket.getCodigo(),
                "Se abrió el ticket " + ticket.getCodigo() + " para " + nombreDe(solicitante) + ": "
                        + ticket.getAsunto() + ". Lo atiende " + nombreDe(asignado) + ".",
                datos, destinatarios);
    }

    private Prioridad validarPrioridad(String codigo) {
        Prioridad prioridad = Prioridad.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe la prioridad '" + codigo + "'."));
        if (!prioridad.isActivo()) {
            throw new ErrorAplicacion("La prioridad '" + codigo + "' está inactiva.");
        }
        return prioridad;
    }

    private List<Categoria> validarCategorias(List<Long> ids) {
        List<Categoria> validas = new ArrayList<>();
        List<String> rechazadas = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            Categoria categoria = Categoria.buscarPorId(id).filter(Categoria::isActivo).orElse(null);
            if (categoria == null) {
                rechazadas.add(String.valueOf(id));
            } else {
                validas.add(categoria);
            }
        }
        if (!rechazadas.isEmpty()) {
            throw new ErrorNoEncontrado("No existen o están inactivas las categorías: "
                    + String.join(", ", rechazadas) + ". No se creó el ticket.");
        }
        return validas;
    }

    private void exigirAdjuntosAdmitidos(List<AdjuntoRecibido> adjuntos) {
        for (AdjuntoRecibido adjunto : adjuntos) {
            if (adjunto.excedeElTamanoMaximo()) {
                throw new ErrorAplicacion("El adjunto '" + adjunto.nombre() + "' pesa más de "
                        + almacen.maximoEnMb() + " MB, que es el máximo permitido. No se creó el ticket.");
            }
        }
    }

    private String adjuntosEnTexto(int cantidad) {
        return cantidad == 0 ? "" : " (" + cantidad + (cantidad == 1 ? " adjunto)" : " adjuntos)");
    }

    // ---------------------------------------------------------------- respuesta del equipo de soporte

    /**
     * Guarda el mensaje del equipo (con sus archivos) y lo envía al solicitante dentro del hilo del ticket. Si el
     * ticket aún no tiene hilo, lo crea: guarda un Message-ID nuevo y este correo es el primero del hilo. El envío va
     * después de confirmar la transacción, así un fallo de envío nunca deshace lo guardado.
     */
    public MensajeEnviado responderAlSolicitante(String codigo, String cuerpo, List<AdjuntoRecibido> adjuntos,
            Usuario autor, String soloLosAsignadosA) {
        exigirAdjuntosAdmitidos(adjuntos);
        exigirTamanoTotal(adjuntos);
        List<AlmacenDeAdjuntos.Guardado> guardados = new ArrayList<>();
        MensajeGuardado guardado;
        try {
            for (AdjuntoRecibido adjunto : adjuntos) {
                guardados.add(almacen.guardar(adjunto));
            }
            guardado = Db.transaccion(() -> guardarMensajeDeSoporte(codigo, cuerpo, autor, soloLosAsignadosA,
                    guardados));
        } catch (RuntimeException ex) {
            almacen.eliminar(guardados);
            throw ex;
        }
        ResultadoEnvio envio = enviarAlSolicitante(guardado, autor, cuerpo, guardados);
        return new MensajeEnviado(guardado.ticket(), guardado.ticket().getSolicitante(), guardados.size(),
                guardado.hiloNuevo(), envio);
    }

    private MensajeGuardado guardarMensajeDeSoporte(String codigo, String cuerpo, Usuario autor,
            String soloLosAsignadosA, List<AlmacenDeAdjuntos.Guardado> guardados) {
        Ticket ticket = Ticket.bloquearPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el ticket " + codigo + "."));
        if (soloLosAsignadosA != null && !soloLosAsignadosA.equals(ticket.getTecnicoAsignadoCi())) {
            throw new ErrorPermiso();
        }
        if (CERRADO.equals(ticket.getEstado())) {
            throw new ErrorAplicacion("El ticket " + codigo + " está cerrado y ya no admite respuestas.");
        }
        if (ticket.getTecnicoAsignadoCi() == null) {
            throw new ErrorAplicacion("El ticket " + codigo + " todavía no tiene técnico asignado.");
        }

        TicketMensaje nuevo = new TicketMensaje();
        nuevo.setTicketCodigo(codigo);
        nuevo.setUsuarioCi(autor.getCi());
        nuevo.setTipoEmisor("SOPORTE");
        nuevo.setCanalOrigen("WEB");
        nuevo.setRemitenteCorreo(autor.getCorreo());
        nuevo.setRemitenteNombre(nombreDe(autor));
        nuevo.setCuerpoMensaje(cuerpo);
        TicketMensaje mensaje = nuevo.crear();
        for (AlmacenDeAdjuntos.Guardado guardado : guardados) {
            TicketAdjuntos adjunto = new TicketAdjuntos();
            adjunto.setTicketMensajeId(mensaje.getId());
            adjunto.setNombreOriginal(guardado.nombreOriginal());
            adjunto.setExtension(guardado.extension());
            adjunto.setNombreAlmacenado(guardado.nombreAlmacenado());
            adjunto.setRutaAlmacenado(guardado.ruta().toString());
            adjunto.crear();
        }

        if (ticket.getFechaRespuesta() == null) {
            ticket.setFechaRespuesta(OffsetDateTime.now());
        }
        boolean hiloNuevo = ticket.getCorreoHilo() == null || ticket.getCorreoHilo().isBlank();
        if (hiloNuevo) {
            ticket.setCorreoHilo("<" + UUID.randomUUID() + "@" + dominioDeMensajes + ">");
        }
        return new MensajeGuardado(ticket.actualizar(), hiloNuevo);
    }

    private ResultadoEnvio enviarAlSolicitante(MensajeGuardado guardado, Usuario autor, String cuerpo,
            List<AlmacenDeAdjuntos.Guardado> guardados) {
        Ticket ticket = guardado.ticket();
        String texto = nombreDe(autor) + ":\n\n" + cuerpo;
        Respuesta contenido;
        if (guardado.hiloNuevo()) {
            Map<String, String> ficha = new LinkedHashMap<>();
            ficha.put("Código", ticket.getCodigo());
            ficha.put("Estado", ticket.getEstado());
            ficha.put("Asunto", ticket.getAsunto());
            ficha.put("Lo atiende", nombreDe(ticket.getTecnicoAsignado()));
            contenido = new Respuesta.Compuesta("Ticket " + ticket.getCodigo(), List.of(
                    new Respuesta.Detalle("Ticket " + ticket.getCodigo(), ficha),
                    new Respuesta.Mensaje("Mensaje del equipo de soporte", texto)));
        } else {
            contenido = new Respuesta.Mensaje("Respuesta a tu ticket " + ticket.getCodigo(), texto);
        }
        String asuntoDelHilo = "[" + ticket.getCodigo() + "] " + ticket.getAsunto();
        List<ArchivoAdjunto> archivos = guardados.stream()
                .map(g -> new ArchivoAdjunto(g.nombreOriginal(), g.ruta())).toList();
        return enviador.enviar(new CorreoSaliente(ticket.getSolicitante().getCorreo(),
                guardado.hiloNuevo() ? asuntoDelHilo : "Re: " + asuntoDelHilo, plantilla.renderizar(contenido),
                guardado.hiloNuevo() ? null : ticket.getCorreoHilo(),
                guardado.hiloNuevo() ? ticket.getCorreoHilo() : null, archivos));
    }

    /** Los archivos de un mismo correo no pueden sumar más que el máximo por archivo: Gmail corta a unos 25 MB. */
    private void exigirTamanoTotal(List<AdjuntoRecibido> adjuntos) {
        long total = adjuntos.stream().mapToLong(AdjuntoRecibido::tamano).sum();
        if (total > almacen.maximoBytes()) {
            throw new ErrorAplicacion(String.format(java.util.Locale.ROOT,
                    "Los archivos suman %.1f MB y el máximo por mensaje es %d MB. Envía los archivos en varios "
                            + "mensajes. No se envió nada.", total / (1024.0 * 1024.0), almacen.maximoEnMb()));
        }
    }

    // ---------------------------------------------------------------- respuesta del solicitante

    /**
     * Guarda la respuesta del solicitante como un mensaje del ticket, con sus adjuntos, y mueve el estado: un ticket
     * que esperaba al cliente o estaba resuelto vuelve a CLIENTE_ESPERANDO_RESPUESTA; uno cerrado no cambia. El
     * técnico asignado recibe una notificación. Todo en una transacción; si falla, se borran los archivos escritos.
     */
    public RespuestaGuardada registrarRespuestaDeCliente(Ticket ticket, Usuario usuario, String correo, String cuerpo,
            List<AdjuntoRecibido> adjuntos) {
        exigirAdjuntosAdmitidos(adjuntos);
        List<AlmacenDeAdjuntos.Guardado> guardados = new ArrayList<>();
        ResultadoDeRespuesta resultado;
        try {
            for (AdjuntoRecibido adjunto : adjuntos) {
                guardados.add(almacen.guardar(adjunto));
            }
            resultado = Db.transaccion(() -> guardarRespuesta(ticket.getCodigo(), usuario, correo, cuerpo, guardados));
        } catch (RuntimeException ex) {
            almacen.eliminar(guardados);
            throw ex;
        }
        enviarAvisos(resultado.aviso());
        return resultado.guardada();
    }

    private ResultadoDeRespuesta guardarRespuesta(String codigo, Usuario usuario, String correo, String cuerpo,
            List<AlmacenDeAdjuntos.Guardado> guardados) {
        Ticket ticket = bloquear(codigo);
        String quien = usuario == null ? correo : nombreDe(usuario);

        TicketMensaje nuevo = new TicketMensaje();
        nuevo.setTicketCodigo(codigo);
        nuevo.setUsuarioCi(usuario == null ? null : usuario.getCi());
        nuevo.setTipoEmisor("CLIENTE");
        nuevo.setCanalOrigen("EMAIL");
        nuevo.setRemitenteCorreo(correo);
        nuevo.setRemitenteNombre(usuario == null ? null : nombreDe(usuario));
        nuevo.setCuerpoMensaje(cuerpo);
        TicketMensaje mensaje = nuevo.crear();
        List<TicketAdjuntos> adjuntosGuardados = new ArrayList<>();
        for (AlmacenDeAdjuntos.Guardado guardado : guardados) {
            TicketAdjuntos adjunto = new TicketAdjuntos();
            adjunto.setTicketMensajeId(mensaje.getId());
            adjunto.setNombreOriginal(guardado.nombreOriginal());
            adjunto.setExtension(guardado.extension());
            adjunto.setNombreAlmacenado(guardado.nombreAlmacenado());
            adjunto.setRutaAlmacenado(guardado.ruta().toString());
            adjuntosGuardados.add(adjunto.crear());
        }

        String anterior = ticket.getEstado();
        boolean reabre = RESUELTO.equals(anterior);
        if (reabre || ESPERANDO_POR_CLIENTE.equals(anterior)) {
            ticket.setEstado(CLIENTE_ESPERANDO_RESPUESTA);
            if (reabre) {
                ticket.setFechaResuelto(null);
            }
            ticket = ticket.actualizar();
            registrar(codigo, reabre ? "TICKET_REABIERTO" : CLIENTE_ESPERANDO_RESPUESTA,
                    quien + " respondió por correo; el estado cambió de " + anterior + " a "
                            + CLIENTE_ESPERANDO_RESPUESTA);
        }
        List<Usuario> destinatarios = guardarNotificacionDeRespuesta(ticket, quien, cuerpo, reabre);
        AvisoDeRespuesta aviso = new AvisoDeRespuesta(ticket, usuario, correo, quien, cuerpo, reabre,
                adjuntosGuardados, destinatarios);
        return new ResultadoDeRespuesta(new RespuestaGuardada(ticket, CERRADO.equals(ticket.getEstado())), aviso);
    }

    /** Guarda la notificación para el técnico asignado y los directores activos, y devuelve a quiénes va. */
    private List<Usuario> guardarNotificacionDeRespuesta(Ticket ticket, String quien, String cuerpo, boolean reabre) {
        Map<String, Usuario> destinatarios = new LinkedHashMap<>();
        if (ticket.getTecnicoAsignadoCi() != null) {
            Usuario.buscarPorCi(ticket.getTecnicoAsignadoCi()).filter(Usuario::isActivo)
                    .ifPresent(tecnico -> destinatarios.put(tecnico.getCi(), tecnico));
        }
        Usuario.listarActivosPorRol(RolSistema.DIRECTOR.getCodigo())
                .forEach(director -> destinatarios.putIfAbsent(director.getCi(), director));
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("ticket", ticket.getCodigo());
        datos.put("estado", ticket.getEstado());
        Notificaciones.guardar(reabre ? "TICKET_REABIERTO" : "RESPUESTA_CLIENTE",
                (reabre ? "Ticket reabierto " : "Respuesta en el ticket ") + ticket.getCodigo(),
                quien + " respondió en el ticket " + ticket.getCodigo() + ": " + ticket.getAsunto()
                        + (reabre ? ". El ticket estaba resuelto y volvió a CLIENTE_ESPERANDO_RESPUESTA." : ".")
                        + " Mensaje: " + recortar(cuerpo, EXTRACTO_EN_NOTIFICACION),
                datos, destinatarios.keySet());
        return List.copyOf(destinatarios.values());
    }

    /**
     * Manda a cada destinatario un correo de aviso propio, fuera del hilo del ticket: asunto distinto y sin
     * {@code In-Reply-To}, para que no se mezcle con la conversación con el solicitante. Va después de confirmar la
     * transacción; un fallo de envío no deshace nada (la cola de reintentos lo reintenta).
     */
    private void enviarAvisos(AvisoDeRespuesta aviso) {
        Ticket ticket = aviso.ticket();
        boolean cerrado = CERRADO.equals(ticket.getEstado());
        String asunto = aviso.reabre() ? "Notificación: ticket " + ticket.getCodigo() + " reabierto"
                : "Notificación: respuesta en el ticket " + ticket.getCodigo() + (cerrado ? " (cerrado)" : "");
        Map<String, String> ficha = new LinkedHashMap<>();
        ficha.put("Código", ticket.getCodigo());
        ficha.put("Asunto", ticket.getAsunto());
        ficha.put("Estado", ticket.getEstado() + (cerrado ? " (el mensaje se guardó, pero no se reabre)" : ""));
        ficha.put("Solicitante", aviso.usuario() == null ? aviso.correo() : nombreDe(aviso.usuario()) + " <"
                + aviso.correo() + ">");
        ficha.put("Lo atiende", ticket.getTecnicoAsignado() == null ? "—" : nombreDe(ticket.getTecnicoAsignado()));
        if (!aviso.adjuntos().isEmpty()) {
            ficha.put("Adjuntos", aviso.adjuntos().stream()
                    .map(a -> "#" + a.getId() + " " + a.getNombreOriginal()).collect(Collectors.joining("; ")));
            ficha.put("Para descargarlos", "Envía VIEW_ADJUNTO[id=" + aviso.adjuntos().get(0).getId()
                    + "] (un archivo por correo)");
        }
        String html = plantilla.renderizar(new Respuesta.Compuesta(asunto, List.of(
                new Respuesta.Detalle("Aviso del ticket " + ticket.getCodigo(), ficha),
                new Respuesta.Mensaje("Mensaje de " + aviso.quien(), recortar(aviso.texto(), EXTRACTO_EN_AVISO)))));
        for (Usuario destinatario : aviso.destinatarios()) {
            enviador.enviar(new CorreoSaliente(destinatario.getCorreo(), asunto, html, null));
        }
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo) + "…";
    }

    // ---------------------------------------------------------------- consulta

    public Pagina<Ticket> listar(Ticket.Filtro filtro, Paginacion paginacion) {
        return new Pagina<>(Ticket.listarFiltrado(filtro, paginacion.limite(), paginacion.desplazamiento()),
                Ticket.contarFiltrado(filtro), paginacion.pagina(), paginacion.limite());
    }

    public VistaDeTicket ver(String codigo) {
        Ticket ticket = buscar(codigo);
        List<Categoria> categorias = TicketCategoria.listarPorTicket(codigo).stream()
                .map(TicketCategoria::getCategoria).toList();
        List<AdjuntoVisible> adjuntos = TicketAdjuntos.listarPorTicket(codigo).stream()
                .map(a -> new AdjuntoVisible(a.getId(), a.getTicketMensajeId(), a.getNombreOriginal(),
                        almacen.tamano(a.getNombreAlmacenado()).orElse(null)))
                .toList();
        return new VistaDeTicket(ticket, ticket.getPrioridad(), categorias, TicketMensaje.listarPorTicket(codigo),
                adjuntos, TicketHistorial.listarPorTicket(codigo));
    }

    /** Busca el adjunto y comprueba que se puede mandar por correo (existe en disco y no pesa de más). */
    public AdjuntoParaEnviar prepararAdjunto(Long id) {
        TicketAdjuntos adjunto = TicketAdjuntos.buscarPorId(id)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe un adjunto con id " + id + "."));
        Path ruta = almacen.resolver(adjunto.getNombreAlmacenado());
        try {
            if (Files.size(ruta) > almacen.maximoBytes()) {
                throw new ErrorAplicacion("El adjunto '" + adjunto.getNombreOriginal() + "' pesa más de "
                        + almacen.maximoEnMb() + " MB y no cabe en un correo.");
            }
        } catch (IOException ex) {
            throw new ErrorNoEncontrado("El archivo del adjunto ya no está disponible en el servidor.");
        }
        String ticketCodigo = TicketMensaje.buscarPorId(adjunto.getTicketMensajeId())
                .map(TicketMensaje::getTicketCodigo).orElse("");
        return new AdjuntoParaEnviar(adjunto, ticketCodigo, ruta);
    }

    // ---------------------------------------------------------------- cambios

    /**
     * Cambia la descripción y/o el estado del ticket (RESUELTO o CERRADO), con un evento de historial por cada cambio. Si
     * {@code soloLosAsignadosA} no es nulo, el ticket debe estar asignado a ese usuario (el caso del técnico).
     */
    public Ticket actualizar(String codigo, String descripcion, String estado, Usuario actor,
            String soloLosAsignadosA) {
        return Db.transaccion(() -> {
            Ticket ticket = bloquear(codigo);
            if (soloLosAsignadosA != null && !soloLosAsignadosA.equals(ticket.getTecnicoAsignadoCi())) {
                throw new ErrorPermiso();
            }
            if (CERRADO.equals(ticket.getEstado())) {
                throw new ErrorAplicacion("El ticket " + codigo + " está cerrado y ya no se puede modificar.");
            }
            boolean cambioDescripcion = descripcion != null && !descripcion.equals(ticket.getDescripcion());
            boolean cambioEstado = estado != null && !estado.equals(ticket.getEstado());
            if (cambioEstado) {
                exigirTransicionValida(ticket, estado);
            }
            if (cambioDescripcion) {
                ticket.setDescripcion(descripcion);
                registrar(codigo, "CAMBIO_DESCRIPCION",
                        nombreDe(actor) + " actualizó la descripción del ticket");
            }
            if (cambioEstado) {
                String anterior = ticket.getEstado();
                if (CERRADO.equals(estado)) {
                    marcarCerrado(ticket);
                    registrar(codigo, EVENTO_CIERRE,
                            nombreDe(actor) + " cambió el estado de " + anterior + " a " + CERRADO);
                } else {
                    ticket.setEstado(RESUELTO);
                    completarFechaResuelto(ticket);
                    registrar(codigo, RESUELTO,
                            nombreDe(actor) + " cambió el estado de " + anterior + " a " + RESUELTO);
                }
            }
            return ticket.actualizar();
        });
    }

    /** Cierre manual: el ticket pasa a CERRADO, que es final (no se reabre). */
    public Ticket cerrar(String codigo, String motivo, Usuario actor) {
        return Db.transaccion(() -> {
            Ticket ticket = bloquear(codigo);
            if (CERRADO.equals(ticket.getEstado())) {
                throw new ErrorAplicacion("El ticket " + codigo + " ya está cerrado y un ticket cerrado no se reabre.");
            }
            marcarCerrado(ticket);
            Ticket cerrado = ticket.actualizar();
            registrar(codigo, EVENTO_CIERRE,
                    nombreDe(actor) + " cerró el ticket. Motivo: " + motivo);
            return cerrado;
        });
    }

    /**
     * Cierre correcto (CU8): pasa a CERRADO los tickets que llevan {@code dias} en RESUELTO sin respuesta del
     * solicitante. Cada uno en su transacción y comprobando otra vez el estado con la fila bloqueada, porque el
     * solicitante puede responder mientras tanto. Devuelve cuántos cerró.
     */
    public int cerrarResueltos(int dias) {
        OffsetDateTime limite = OffsetDateTime.now().minusDays(dias);
        int cerrados = 0;
        for (String codigo : Ticket.listarCodigosResueltosAntesDe(limite)) {
            boolean cerrado = Db.transaccion(() -> {
                Ticket ticket = bloquear(codigo);
                if (!RESUELTO.equals(ticket.getEstado()) || ticket.getFechaResuelto() == null
                        || !ticket.getFechaResuelto().isBefore(limite)) {
                    return false;
                }
                marcarCerrado(ticket);
                ticket.actualizar();
                registrar(codigo, "CIERRE_AUTOMATICO",
                        "El sistema cerró el ticket tras " + dias + " días resuelto sin respuesta del solicitante");
                return true;
            });
            if (cerrado) {
                cerrados++;
            }
        }
        return cerrados;
    }

    /** RESUELTO solo desde un estado en atención; CERRADO desde cualquiera (el ticket cerrado ya se descartó antes). */
    private void exigirTransicionValida(Ticket ticket, String estadoNuevo) {
        boolean desdeUnEstadoValido = CLIENTE_ESPERANDO_RESPUESTA.equals(ticket.getEstado())
                || ESPERANDO_POR_CLIENTE.equals(ticket.getEstado());
        boolean valida = CERRADO.equals(estadoNuevo) || (RESUELTO.equals(estadoNuevo) && desdeUnEstadoValido);
        if (!valida) {
            throw new ErrorAplicacion("No se puede pasar el ticket de " + ticket.getEstado() + " a " + estadoNuevo
                    + ". Solo se marca RESUELTO (desde " + CLIENTE_ESPERANDO_RESPUESTA + " o "
                    + ESPERANDO_POR_CLIENTE + ") o CERRADO.");
        }
    }

    /** Pasa a CERRADO con su fecha; si nunca se resolvió, la fecha de resolución se completa con la del cierre. */
    private void marcarCerrado(Ticket ticket) {
        ticket.setEstado(CERRADO);
        OffsetDateTime ahora = OffsetDateTime.now();
        ticket.setFechaCierre(ahora);
        if (ticket.getFechaResuelto() == null) {
            ticket.setFechaResuelto(ahora);
        }
    }

    private void completarFechaResuelto(Ticket ticket) {
        if (ticket.getFechaResuelto() == null) {
            ticket.setFechaResuelto(OffsetDateTime.now());
        }
    }

    private Ticket buscar(String codigo) {
        return Ticket.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el ticket " + codigo + "."));
    }

    /** Como {@link #buscar}, pero bloquea la fila hasta el fin de la transacción. */
    private Ticket bloquear(String codigo) {
        return Ticket.bloquearPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el ticket " + codigo + "."));
    }

    /** El historial es solo texto: el mensaje ya dice quién hizo cada cosa. */
    private void registrar(String ticketCodigo, String tipoEvento, String mensaje) {
        TicketHistorial evento = new TicketHistorial();
        evento.setTicketCodigo(ticketCodigo);
        evento.setTipoEvento(tipoEvento);
        evento.setMensaje(mensaje);
        evento.crear();
    }

    private String nombreDe(Usuario usuario) {
        return (usuario.getNombre() + " " + (usuario.getApellido() == null ? "" : usuario.getApellido())).trim();
    }

    /** Solo se usa para describir el rol del que pide, sin exponer el modelo al controlador. */
    boolean esTecnico(Usuario usuario) {
        return RolSistema.TECNICO.getCodigo().equals(usuario.getRolCodigo());
    }
}
