package com.tecnoweb.correo.modules.bandeja;

import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Asignacion;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.TicketHistorial;
import com.tecnoweb.correo.core.models.Usuario;
import java.util.List;
import java.util.Set;

/** Solo consulta: ningún método de esta clase escribe en la base. */
public class BandejaServicio {
    static final Set<String> DE_TICKETS = Set.of("MIS_TICKETS", "POR_RESPONDER", "ESPERANDO_CLIENTE", "SLA_EN_RIESGO",
            "SIN_ASIGNAR", "RESUELTOS");
    static final String SOLICITUDES = "SOLICITUDES";
    private static final Set<String> SOLO_DIRECTOR = Set.of("SIN_ASIGNAR", SOLICITUDES);
    private static final Set<String> SIEMPRE_DEL_REMITENTE = Set.of("MIS_TICKETS", "POR_RESPONDER",
            "ESPERANDO_CLIENTE");

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo).orElseThrow(ErrorPermiso::new);
    }

    /**
     * @param remitenteCi quien consulta; las bandejas "mías" son siempre las suyas
     * @param soloDeCi    el CI al que se limita la consulta (el técnico), o nulo si ve todo (el director)
     */
    public Pagina<Ticket> bandejaDeTickets(String tipo, String remitenteCi, String soloDeCi, Paginacion paginacion) {
        verificarAcceso(tipo, soloDeCi);
        String tecnico = SIEMPRE_DEL_REMITENTE.contains(tipo) ? remitenteCi : soloDeCi;
        return new Pagina<>(Ticket.listarBandeja(tipo, tecnico, paginacion.limite(), paginacion.desplazamiento()),
                Ticket.contarBandeja(tipo, tecnico), paginacion.pagina(), paginacion.limite());
    }

    public Pagina<Asignacion> solicitudes(String soloDeCi, Paginacion paginacion) {
        verificarAcceso(SOLICITUDES, soloDeCi);
        return new Pagina<>(Asignacion.listarPendientes(paginacion.limite(), paginacion.desplazamiento()),
                Asignacion.contarFiltrado(null, "PENDIENTE", null, null), paginacion.pagina(), paginacion.limite());
    }

    public List<TicketHistorial> historial(String ticketCodigo, String tipoEvento) {
        Ticket.buscarPorCodigo(ticketCodigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el ticket " + ticketCodigo + "."));
        return TicketHistorial.listarPorTicket(ticketCodigo, tipoEvento);
    }

    private void verificarAcceso(String tipo, String soloDeCi) {
        if (soloDeCi != null && SOLO_DIRECTOR.contains(tipo)) {
            throw new ErrorPermiso();
        }
    }
}
