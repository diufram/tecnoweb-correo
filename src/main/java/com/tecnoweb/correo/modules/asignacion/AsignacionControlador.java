package com.tecnoweb.correo.modules.asignacion;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Asignacion;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AsignacionControlador {
    private static final String FORMATO_TICKET = "^TCK-\\d{7}$";
    private static final String MENSAJE_TICKET = "debe tener la forma TCK- seguido de 7 dígitos, por ejemplo TCK-0000105";
    private static final String ESTADOS = "^(PENDIENTE|APROBADA|RECHAZADA)$";
    private static final String TIPOS = "^(AUTOMATICA|ASIGNACION_DIRECTA|SOLICITUD_TECNICO)$";
    private static final int MOTIVO_MAX = 500;

    private final AsignacionServicio servicio;

    public AsignacionControlador(AsignacionServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ticket_codigo", "estado", "tipo_origen", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        String ticket = v.campo("ticket_codigo").texto().patron(FORMATO_TICKET, MENSAJE_TICKET).valor();
        String estado = v.campo("estado").texto().patron(ESTADOS, "debe ser PENDIENTE, APROBADA o RECHAZADA").valor();
        String tipo = v.campo("tipo_origen").texto()
                .patron(TIPOS, "debe ser AUTOMATICA, ASIGNACION_DIRECTA o SOLICITUD_TECNICO").valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        Pagina<Asignacion> pagina = servicio.listar(ticket, estado, tipo, soloDelTecnico(correoRemitente), paginacion);
        List<List<String>> filas = pagina.registros().stream().map(a -> {
            AsignacionServicio.Participantes p = servicio.participantes(a);
            return List.of(String.valueOf(a.getId()), a.getTicketCodigo(), a.getEstado(), a.getTipoOrigen(),
                    nombreDe(p.solicito()), nombreDe(p.asignado()), fecha(a.getFechaCreacion()));
        }).toList();
        return new Respuesta.Tabla(pagina.titulo("Asignaciones"),
                List.of("Id", "Ticket", "Estado", "Tipo", "Solicitó", "Asignado a", "Creada"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        return detalleDe("Asignación " + id, servicio.ver(id, soloDelTecnico(correoRemitente)));
    }

    /** El director asigna directamente; el técnico solicita, y para eso el motivo es obligatorio. */
    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("ticket_codigo", "tecnico_ci", "motivo");
        Validador v = new Validador(comando::valor);
        String ticket = v.campo("ticket_codigo").texto().requerido().patron(FORMATO_TICKET, MENSAJE_TICKET).valor();
        String tecnico = v.campo("tecnico_ci").texto().requerido().minCaracteres(Usuario.CI_MIN)
                .maxCaracteres(Usuario.CI_MAX).valor();
        String motivo = v.campo("motivo").texto().minCaracteres(3).maxCaracteres(MOTIVO_MAX).valor();
        v.verificar();
        Usuario remitente = servicio.remitente(correoRemitente);
        if (esDirector(remitente)) {
            Asignacion asignacion = servicio.asignarDirecto(ticket, tecnico, motivo, remitente);
            return detalleDe("Ticket Asignado", servicio.ver(asignacion.getId(), null));
        }
        if (motivo == null) {
            throw new ErrorValidacion(Map.of("motivo", "es obligatorio cuando un técnico solicita la asignación"));
        }
        Asignacion solicitud = servicio.solicitar(ticket, tecnico, motivo, remitente);
        return detalleDe("Solicitud de Asignación Registrada", servicio.ver(solicitud.getId(), null));
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("id", "estado", "motivo_resolucion");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        String estado = v.campo("estado").texto().requerido()
                .patron("^(APROBADA|RECHAZADA)$", "debe ser APROBADA o RECHAZADA").valor();
        String motivo = v.campo("motivo_resolucion").texto().minCaracteres(3).maxCaracteres(MOTIVO_MAX).valor();
        v.verificar();
        if ("RECHAZADA".equals(estado) && motivo == null) {
            throw new ErrorValidacion(Map.of("motivo_resolucion", "es obligatorio al rechazar una solicitud"));
        }
        Asignacion resuelta = servicio.resolver(id, estado, motivo, servicio.remitente(correoRemitente));
        return detalleDe("Solicitud " + (resuelta.getEstado().equals("APROBADA") ? "Aprobada" : "Rechazada"),
                servicio.ver(id, null));
    }

    // ---------------------------------------------------------------- formato

    /** El técnico solo ve sus trámites: devuelve su CI para filtrar, o nulo si es director. */
    private String soloDelTecnico(String correoRemitente) {
        Usuario remitente = servicio.remitente(correoRemitente);
        return esDirector(remitente) ? null : remitente.getCi();
    }

    private boolean esDirector(Usuario usuario) {
        return RolSistema.DIRECTOR.getCodigo().equals(usuario.getRolCodigo());
    }

    private Respuesta detalleDe(String titulo, AsignacionServicio.VistaDeAsignacion vista) {
        Asignacion a = vista.asignacion();
        AsignacionServicio.Participantes p = vista.participantes();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Id", String.valueOf(a.getId()));
        campos.put("Ticket", a.getTicketCodigo());
        campos.put("Estado", a.getEstado());
        campos.put("Tipo", a.getTipoOrigen());
        campos.put("Solicitó", nombreDe(p.solicito()));
        campos.put("Asignado a", nombreDe(p.asignado()));
        campos.put("Aprobó o rechazó", nombreDe(p.resolvio()));
        campos.put("Motivo de la solicitud", vacioSiNulo(a.getMotivoSolicitud()));
        campos.put("Motivo de la resolución", vacioSiNulo(a.getMotivoResolucion()));
        campos.put("Creada", fecha(a.getFechaCreacion()));
        campos.put("Actualizada", fecha(a.getFechaActualizacion()));
        return new Respuesta.Detalle(titulo, campos);
    }

    private String nombreDe(Usuario usuario) {
        return usuario == null ? "—" : (usuario.getNombre() + " " + vacioSiNulo(usuario.getApellido())).trim()
                + " (CI " + usuario.getCi() + ")";
    }
}
