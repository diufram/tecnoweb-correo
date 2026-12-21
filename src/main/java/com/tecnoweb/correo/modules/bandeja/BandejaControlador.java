package com.tecnoweb.correo.modules.bandeja;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Asignacion;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.TicketHistorial;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.List;

public class BandejaControlador {
    private static final String FORMATO_TICKET = "^TCK-\\d{7}$";
    private static final String MENSAJE_TICKET = "debe tener la forma TCK- seguido de 7 dígitos, por ejemplo TCK-0000105";
    private static final String TIPOS = "^(MIS_TICKETS|POR_RESPONDER|ESPERANDO_CLIENTE|SLA_EN_RIESGO|SIN_ASIGNAR|"
            + "SOLICITUDES|RESUELTOS)$";
    private static final String MENSAJE_TIPOS = "debe ser MIS_TICKETS, POR_RESPONDER, ESPERANDO_CLIENTE, "
            + "SLA_EN_RIESGO, SIN_ASIGNAR, SOLICITUDES o RESUELTOS";
    private static final int ASUNTO_EN_TABLA = 50;
    private static final int MOTIVO_EN_TABLA = 60;

    private final BandejaServicio servicio;

    public BandejaControlador(BandejaServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("tipo", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        String tipo = v.campo("tipo").texto().requerido().patron(TIPOS, MENSAJE_TIPOS).valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        Usuario remitente = servicio.remitente(correoRemitente);
        String soloDe = RolSistema.DIRECTOR.getCodigo().equals(remitente.getRolCodigo()) ? null : remitente.getCi();
        if (BandejaServicio.SOLICITUDES.equals(tipo)) {
            return solicitudes(servicio.solicitudes(soloDe, paginacion));
        }
        return tickets(tipo, servicio.bandejaDeTickets(tipo, remitente.getCi(), soloDe, paginacion));
    }

    public Respuesta historial(Comando comando, String correoRemitente) {
        comando.verificarParametros("ticket_codigo", "tipo_evento");
        Validador v = new Validador(comando::valor);
        String codigo = v.campo("ticket_codigo").texto().requerido().patron(FORMATO_TICKET, MENSAJE_TICKET).valor();
        String tipoEvento = v.campo("tipo_evento").texto().minCaracteres(1).maxCaracteres(40)
                .patron("^[A-Z_]+$", "debe estar en mayúsculas, por ejemplo ASIGNACION").valor();
        v.verificar();
        List<List<String>> filas = servicio.historial(codigo, tipoEvento).stream().map(this::filaDeEvento).toList();
        return new Respuesta.Tabla("Historial de " + codigo, List.of("Fecha", "Evento", "Mensaje"), filas);
    }

    // ---------------------------------------------------------------- formato

    private Respuesta tickets(String tipo, Pagina<Ticket> pagina) {
        List<List<String>> filas = pagina.registros().stream()
                .map(t -> List.of(t.getCodigo(), recortar(t.getAsunto(), ASUNTO_EN_TABLA), t.getEstado(),
                        t.getPrioridadCodigo(), t.getTecnicoAsignado() == null ? "—" : nombreDe(t.getTecnicoAsignado()),
                        nombreDe(t.getSolicitante()), fecha(t.getFechaCreacion())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Bandeja " + tipo),
                List.of("Código", "Asunto", "Estado", "Prioridad", "Técnico", "Solicitante", "Creado"), filas);
    }

    private Respuesta solicitudes(Pagina<Asignacion> pagina) {
        List<List<String>> filas = pagina.registros().stream()
                .map(a -> List.of(String.valueOf(a.getId()), a.getTicketCodigo(), a.getTipoOrigen(),
                        recortar(vacioSiNulo(a.getMotivoSolicitud()), MOTIVO_EN_TABLA), fecha(a.getFechaCreacion())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Bandeja SOLICITUDES"),
                List.of("Id", "Ticket", "Origen", "Motivo", "Fecha"), filas);
    }

    private List<String> filaDeEvento(TicketHistorial evento) {
        String mensaje = evento.getMensaje() == null || evento.getMensaje().isBlank() ? "Sistema"
                : evento.getMensaje();
        return List.of(fecha(evento.getFechaCreacion()), evento.getTipoEvento(), mensaje);
    }

    private String nombreDe(Usuario usuario) {
        return (usuario.getNombre() + " " + vacioSiNulo(usuario.getApellido())).trim();
    }
}
