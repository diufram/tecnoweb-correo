package com.tecnoweb.correo.modules.asignacion;

import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Asignacion;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.TicketCategoria;
import com.tecnoweb.correo.core.models.TicketHistorial;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioAsignacion;
import com.tecnoweb.correo.core.notificaciones.Notificaciones;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AsignacionServicio {
    static final String PENDIENTE = "PENDIENTE";
    static final String APROBADA = "APROBADA";
    static final String RECHAZADA = "RECHAZADA";

    public record Participantes(Usuario solicito, Usuario asignado, Usuario resolvio) {
    }

    public record VistaDeAsignacion(Asignacion asignacion, Participantes participantes) {
    }

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo).orElseThrow(ErrorPermiso::new);
    }

    // ---------------------------------------------------------------- consulta

    /** Si {@code soloDe} no es nulo, solo los trámites en los que participa ese usuario (el caso del técnico). */
    public Pagina<Asignacion> listar(String ticketCodigo, String estado, String tipoOrigen, String soloDe,
            Paginacion paginacion) {
        return new Pagina<>(Asignacion.listarFiltrado(ticketCodigo, estado, tipoOrigen, soloDe, paginacion.limite(),
                paginacion.desplazamiento()), Asignacion.contarFiltrado(ticketCodigo, estado, tipoOrigen, soloDe),
                paginacion.pagina(), paginacion.limite());
    }

    public VistaDeAsignacion ver(Long id, String soloDe) {
        Asignacion asignacion = buscar(id);
        Participantes participantes = participantes(asignacion);
        if (soloDe != null && !participaA(asignacion, soloDe)) {
            throw new ErrorPermiso();
        }
        return new VistaDeAsignacion(asignacion, participantes);
    }

    public Participantes participantes(Asignacion asignacion) {
        List<UsuarioAsignacion> filas = UsuarioAsignacion.listarPorAsignacion(asignacion.getId());
        return new Participantes(usuarioCon(filas, "SOLICITANTE"), usuarioCon(filas, "TECNICO_ASIGNADO"),
                usuarioCon(filas, "APROBADOR"));
    }

    // ---------------------------------------------------------------- cambios

    /** El director asigna directamente: el ticket cambia de técnico en el acto. */
    public Asignacion asignarDirecto(String ticketCodigo, String tecnicoCi, String motivo, Usuario director) {
        return Db.transaccion(() -> {
            Ticket ticket = buscarTicketAbierto(ticketCodigo);
            Usuario destino = validarDestino(ticket, tecnicoCi);
            Asignacion asignacion = crear(ticket, APROBADA, "ASIGNACION_DIRECTA", motivo, null);
            participar(asignacion, destino, "TECNICO_ASIGNADO");
            participar(asignacion, director, "APROBADOR");
            cambiarTecnico(ticket, destino, director);
            return asignacion;
        });
    }

    /** El técnico pide pasar un ticket suyo a otro usuario; no cambia nada hasta que un director la apruebe. */
    public Asignacion solicitar(String ticketCodigo, String tecnicoCi, String motivo, Usuario tecnico) {
        return Db.transaccion(() -> {
            Ticket ticket = buscarTicketAbierto(ticketCodigo);
            if (!tecnico.getCi().equals(ticket.getTecnicoAsignadoCi())) {
                throw new ErrorPermiso();
            }
            if (tecnico.getCi().equals(tecnicoCi)) {
                throw new ErrorAplicacion("No puedes solicitar que el ticket se asigne a ti mismo.");
            }
            if (Asignacion.buscarPendienteDeTicket(ticketCodigo).isPresent()) {
                throw new ErrorAplicacion("El ticket " + ticketCodigo
                        + " ya tiene una solicitud de asignación pendiente (RN-16).");
            }
            Usuario destino = validarDestino(ticket, tecnicoCi);
            Asignacion asignacion = crear(ticket, PENDIENTE, "SOLICITUD_TECNICO", motivo, null);
            participar(asignacion, tecnico, "SOLICITANTE");
            participar(asignacion, destino, "TECNICO_ASIGNADO");

            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("ticket", ticketCodigo);
            datos.put("asignacion_id", asignacion.getId());
            datos.put("solicitante_ci", tecnico.getCi());
            datos.put("tecnico_destino_ci", destino.getCi());
            Notificaciones.guardar("SOLICITUD_ASIGNACION", "Solicitud de asignación del ticket " + ticketCodigo,
                    nombreDe(tecnico) + " solicita pasar el ticket " + ticketCodigo + " a " + nombreDe(destino)
                            + ". Motivo: " + motivo,
                    datos, directoresActivos());
            return asignacion;
        });
    }

    /** El director aprueba o rechaza una solicitud pendiente. Solo aprobarla cambia el técnico del ticket. */
    public Asignacion resolver(Long id, String estado, String motivoResolucion, Usuario director) {
        return Db.transaccion(() -> {
            Asignacion asignacion = buscar(id);
            if (!PENDIENTE.equals(asignacion.getEstado())) {
                throw new ErrorAplicacion("La asignación " + id + " ya está " + asignacion.getEstado()
                        + "; solo se resuelven las solicitudes PENDIENTE.");
            }
            Participantes participantes = participantes(asignacion);
            if (APROBADA.equals(estado)) {
                Ticket ticket = buscarTicketAbierto(asignacion.getTicketCodigo());
                Usuario destino = validarDestino(ticket, participantes.asignado().getCi());
                cambiarTecnico(ticket, destino, director);
            }
            asignacion.setEstado(estado);
            asignacion.setMotivoResolucion(motivoResolucion);
            Asignacion resuelta = asignacion.actualizar();
            if (UsuarioAsignacion.buscarPorId(id, director.getCi()).isEmpty()) {
                participar(resuelta, director, "APROBADOR");
            }
            notificarResolucion(resuelta, participantes, estado, director);
            return resuelta;
        });
    }

    // ---------------------------------------------------------------- reglas

    private Asignacion crear(Ticket ticket, String estado, String tipoOrigen, String motivoSolicitud,
            String motivoResolucion) {
        Asignacion asignacion = new Asignacion();
        asignacion.setTicketCodigo(ticket.getCodigo());
        asignacion.setEstado(estado);
        asignacion.setTipoOrigen(tipoOrigen);
        asignacion.setMotivoSolicitud(motivoSolicitud);
        asignacion.setMotivoResolucion(motivoResolucion);
        return asignacion.crear();
    }

    private void participar(Asignacion asignacion, Usuario usuario, String rol) {
        if (UsuarioAsignacion.buscarPorId(asignacion.getId(), usuario.getCi()).isPresent()) {
            return;
        }
        UsuarioAsignacion participante = new UsuarioAsignacion();
        participante.setAsignacionId(asignacion.getId());
        participante.setUsuarioCi(usuario.getCi());
        participante.setRolParticipacion(rol);
        participante.crear();
    }

    private Ticket buscarTicketAbierto(String codigo) {
        Ticket ticket = Ticket.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el ticket " + codigo + "."));
        if ("CERRADO".equals(ticket.getEstado()) || "RESUELTO".equals(ticket.getEstado())) {
            throw new ErrorAplicacion("El ticket " + codigo + " está " + ticket.getEstado()
                    + " y ya no se puede reasignar.");
        }
        return ticket;
    }

    /** El destino debe existir, estar activo, ser personal de plataforma y atender la prioridad y alguna categoría. */
    private Usuario validarDestino(Ticket ticket, String tecnicoCi) {
        Usuario destino = Usuario.buscarPorCi(tecnicoCi)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe un usuario con CI " + tecnicoCi + "."));
        if (!destino.isActivo() || !destino.getRol().isEsInterno()) {
            throw new ErrorAplicacion("El usuario " + tecnicoCi + " no está activo o no es personal de soporte.");
        }
        if (tecnicoCi.equals(ticket.getTecnicoAsignadoCi())) {
            throw new ErrorAplicacion(nombreDe(destino) + " ya atiende el ticket " + ticket.getCodigo() + ".");
        }
        List<Long> categorias = TicketCategoria.listarPorTicket(ticket.getCodigo()).stream()
                .map(relacion -> relacion.getCategoriaId()).toList();
        if (categorias.isEmpty() || !Usuario.atiende(tecnicoCi, ticket.getPrioridadCodigo(), categorias)) {
            throw new ErrorAplicacion(nombreDe(destino) + " no atiende la prioridad " + ticket.getPrioridadCodigo()
                    + " y al menos una de las categorías del ticket " + ticket.getCodigo() + ".");
        }
        return destino;
    }

    private void cambiarTecnico(Ticket ticket, Usuario destino, Usuario quienLoHace) {
        String anterior = ticket.getTecnicoAsignado() == null ? null : nombreDe(ticket.getTecnicoAsignado());
        ticket.setTecnicoAsignadoCi(destino.getCi());
        ticket.actualizar();
        TicketHistorial evento = new TicketHistorial();
        evento.setTicketCodigo(ticket.getCodigo());
        evento.setTipoEvento(anterior == null ? "ASIGNACION" : "REASIGNACION");
        evento.setMensaje(nombreDe(quienLoHace) + " asignó el ticket a " + nombreDe(destino)
                + (anterior == null ? "" : " (antes: " + anterior + ")"));
        evento.crear();

        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("ticket", ticket.getCodigo());
        datos.put("tecnico_asignado_ci", destino.getCi());
        Notificaciones.guardar("TICKET_ASIGNADO", "Se te asignó el ticket " + ticket.getCodigo(),
                "Se te asignó el ticket " + ticket.getCodigo() + ": " + ticket.getAsunto() + ".", datos,
                List.of(destino.getCi()));
    }

    private void notificarResolucion(Asignacion asignacion, Participantes participantes, String estado,
            Usuario director) {
        if (participantes.solicito() == null) {
            return;
        }
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("ticket", asignacion.getTicketCodigo());
        datos.put("asignacion_id", asignacion.getId());
        datos.put("estado", estado);
        String resultado = APROBADA.equals(estado) ? "aprobó" : "rechazó";
        Notificaciones.guardar("SOLICITUD_RESUELTA", "Solicitud de asignación " + estado.toLowerCase(),
                nombreDe(director) + " " + resultado + " tu solicitud sobre el ticket "
                        + asignacion.getTicketCodigo()
                        + (asignacion.getMotivoResolucion() == null ? "" : ". " + asignacion.getMotivoResolucion()),
                datos, List.of(participantes.solicito().getCi()));
    }

    private List<String> directoresActivos() {
        return Usuario.listarActivosPorRol(RolSistema.DIRECTOR.getCodigo()).stream().map(Usuario::getCi).toList();
    }

    private boolean participaA(Asignacion asignacion, String ci) {
        return UsuarioAsignacion.buscarPorId(asignacion.getId(), ci).isPresent();
    }

    private Usuario usuarioCon(List<UsuarioAsignacion> filas, String rol) {
        Optional<UsuarioAsignacion> fila = filas.stream().filter(f -> rol.equals(f.getRolParticipacion())).findFirst();
        return fila.map(UsuarioAsignacion::getUsuario).orElse(null);
    }

    private Asignacion buscar(Long id) {
        return Asignacion.buscarPorId(id)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe una asignación con id " + id + "."));
    }

    private String nombreDe(Usuario usuario) {
        return (usuario.getNombre() + " " + (usuario.getApellido() == null ? "" : usuario.getApellido())).trim();
    }
}
