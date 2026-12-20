package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Ticket {
    private static final String COLUMNAS = "codigo, solicitante_ci, tecnico_asignado_ci, prioridad_codigo, asunto, descripcion, estado, correo_hilo, fecha_creacion, fecha_respuesta, fecha_resuelto, fecha_cierre, fecha_actualizacion";

    private String codigo;
    private String solicitanteCi;
    private Usuario solicitante;
    private String tecnicoAsignadoCi;
    private Usuario tecnicoAsignado;
    private String prioridadCodigo;
    private Prioridad prioridad;
    private String asunto;
    private String descripcion;
    private String estado = "EN_ESPERA";
    private String correoHilo;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaRespuesta;
    private OffsetDateTime fechaResuelto;
    private OffsetDateTime fechaCierre;
    private OffsetDateTime fechaActualizacion;

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getSolicitanteCi() {
        return solicitanteCi;
    }

    public void setSolicitanteCi(String solicitanteCi) {
        this.solicitanteCi = solicitanteCi;
        this.solicitante = null;
    }

    public Usuario getSolicitante() {
        if (solicitante == null && solicitanteCi != null) {
            solicitante = Usuario.buscarPorCi(solicitanteCi).orElse(null);
        }
        return solicitante;
    }

    public void setSolicitante(Usuario solicitante) {
        this.solicitante = solicitante;
        this.solicitanteCi = solicitante == null ? null : solicitante.getCi();
    }

    public String getTecnicoAsignadoCi() {
        return tecnicoAsignadoCi;
    }

    public void setTecnicoAsignadoCi(String tecnicoAsignadoCi) {
        this.tecnicoAsignadoCi = tecnicoAsignadoCi;
        this.tecnicoAsignado = null;
    }

    public Usuario getTecnicoAsignado() {
        if (tecnicoAsignado == null && tecnicoAsignadoCi != null) {
            tecnicoAsignado = Usuario.buscarPorCi(tecnicoAsignadoCi).orElse(null);
        }
        return tecnicoAsignado;
    }

    public void setTecnicoAsignado(Usuario tecnicoAsignado) {
        this.tecnicoAsignado = tecnicoAsignado;
        this.tecnicoAsignadoCi = tecnicoAsignado == null ? null : tecnicoAsignado.getCi();
    }

    public String getPrioridadCodigo() {
        return prioridadCodigo;
    }

    public void setPrioridadCodigo(String prioridadCodigo) {
        this.prioridadCodigo = prioridadCodigo;
        this.prioridad = null;
    }

    public Prioridad getPrioridad() {
        if (prioridad == null && prioridadCodigo != null) {
            prioridad = Prioridad.buscarPorCodigo(prioridadCodigo).orElse(null);
        }
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
        this.prioridadCodigo = prioridad == null ? null : prioridad.getCodigo();
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String asunto) {
        this.asunto = asunto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getCorreoHilo() {
        return correoHilo;
    }

    public void setCorreoHilo(String correoHilo) {
        this.correoHilo = correoHilo;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaRespuesta() {
        return fechaRespuesta;
    }

    public void setFechaRespuesta(OffsetDateTime fechaRespuesta) {
        this.fechaRespuesta = fechaRespuesta;
    }

    public OffsetDateTime getFechaResuelto() {
        return fechaResuelto;
    }

    public void setFechaResuelto(OffsetDateTime fechaResuelto) {
        this.fechaResuelto = fechaResuelto;
    }

    public OffsetDateTime getFechaCierre() {
        return fechaCierre;
    }

    public void setFechaCierre(OffsetDateTime fechaCierre) {
        this.fechaCierre = fechaCierre;
    }

    public OffsetDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(OffsetDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public static Optional<Ticket> buscarPorCodigo(String codigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket WHERE codigo = ?", Ticket::desde, codigo);
    }

    public static List<Ticket> listarAbiertosDeTecnico(String tecnicoCi) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket WHERE tecnico_asignado_ci = ? "
                + "AND estado NOT IN ('RESUELTO', 'CERRADO') ORDER BY codigo", Ticket::desde, tecnicoCi);
    }

    public static List<Ticket> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket ORDER BY codigo", Ticket::desde);
    }

    public Ticket crear() {
        return Db.consultarUno(
                "INSERT INTO ticket (codigo, solicitante_ci, tecnico_asignado_ci, prioridad_codigo, asunto, descripcion, estado, correo_hilo, fecha_creacion, fecha_respuesta, fecha_resuelto, fecha_cierre, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, now(), ?, ?, ?, now()) RETURNING " + COLUMNAS,
                Ticket::desde,
                codigo,
                solicitanteCi,
                tecnicoAsignadoCi,
                prioridadCodigo,
                asunto,
                descripcion,
                estado,
                correoHilo,
                fechaRespuesta,
                fechaResuelto,
                fechaCierre)
                .orElseThrow();
    }

    public Ticket actualizar() {
        return Db.consultarUno(
                "UPDATE ticket SET solicitante_ci = ?, tecnico_asignado_ci = ?, prioridad_codigo = ?, asunto = ?, descripcion = ?, estado = ?, correo_hilo = ?, fecha_respuesta = ?, fecha_resuelto = ?, fecha_cierre = ?, fecha_actualizacion = now() WHERE codigo = ? RETURNING " + COLUMNAS,
                Ticket::desde,
                solicitanteCi,
                tecnicoAsignadoCi,
                prioridadCodigo,
                asunto,
                descripcion,
                estado,
                correoHilo,
                fechaRespuesta,
                fechaResuelto,
                fechaCierre,
                codigo)
                .orElseThrow(() -> new IllegalStateException("No existe Ticket para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM ticket WHERE codigo = ?", codigo) > 0;
    }

    private static Ticket desde(ResultSet fila) throws SQLException {
        Ticket ticket = new Ticket();
        ticket.setCodigo(fila.getString("codigo"));
        ticket.setSolicitanteCi(fila.getString("solicitante_ci"));
        ticket.setTecnicoAsignadoCi(fila.getString("tecnico_asignado_ci"));
        ticket.setPrioridadCodigo(fila.getString("prioridad_codigo"));
        ticket.setAsunto(fila.getString("asunto"));
        ticket.setDescripcion(fila.getString("descripcion"));
        ticket.setEstado(fila.getString("estado"));
        ticket.setCorreoHilo(fila.getString("correo_hilo"));
        ticket.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        ticket.setFechaRespuesta(fila.getObject("fecha_respuesta", OffsetDateTime.class));
        ticket.setFechaResuelto(fila.getObject("fecha_resuelto", OffsetDateTime.class));
        ticket.setFechaCierre(fila.getObject("fecha_cierre", OffsetDateTime.class));
        ticket.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return ticket;
    }
}
