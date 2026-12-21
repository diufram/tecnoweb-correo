package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class Ticket {
    private static final String COLUMNAS = "codigo, solicitante_ci, tecnico_asignado_ci, prioridad_codigo, asunto, descripcion, estado, correo_hilo, fecha_creacion, fecha_respuesta, fecha_resuelto, fecha_cierre, fecha_actualizacion";

    /** Cuándo recibió el ticket {@code t} su técnico actual (la de creación si no hay asignación aprobada). */
    private static final String FECHA_DE_ASIGNACION = "coalesce((SELECT max(a.fecha_actualizacion) FROM asignacion a "
            + "JOIN usuario_asignacion ua ON ua.asignacion_id = a.id AND ua.rol_participacion = 'TECNICO_ASIGNADO' "
            + "AND ua.usuario_ci = t.tecnico_asignado_ci WHERE a.ticket_codigo = t.codigo "
            + "AND a.estado = 'APROBADA'), t.fecha_creacion)";
    /** Segundos en ESPERANDO_POR_CLIENTE del ticket {@code t}, entre la asignación y la resolución. */
    private static final String PAUSA_EN_SEGUNDOS = "coalesce((SELECT sum(extract(epoch FROM greatest(interval '0', "
            + "least(p.fin, t.fecha_resuelto) - greatest(p.inicio, " + FECHA_DE_ASIGNACION + ")))) FROM ("
            + "SELECT min(s.inicio) AS inicio, s.fin FROM (SELECT m.fecha_creacion AS inicio, "
            + "(SELECT min(c.fecha_creacion) FROM ticket_mensaje c WHERE c.ticket_codigo = m.ticket_codigo "
            + "AND c.tipo_emisor = 'CLIENTE' AND c.fecha_creacion > m.fecha_creacion) AS fin "
            + "FROM ticket_mensaje m WHERE m.ticket_codigo = t.codigo AND m.tipo_emisor = 'SOPORTE') s "
            + "GROUP BY s.fin) p), 0)";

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

    /** Lee el ticket y bloquea su fila hasta el fin de la transacción. */
    public static Optional<Ticket> bloquearPorCodigo(String codigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket WHERE codigo = ? FOR UPDATE", Ticket::desde, codigo);
    }

    public static Optional<Ticket> buscarPorCorreoHilo(String correoHilo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket WHERE correo_hilo = ?", Ticket::desde, correoHilo);
    }

    public static List<Ticket> listarAbiertosDeTecnico(String tecnicoCi) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket WHERE tecnico_asignado_ci = ? "
                + "AND estado NOT IN ('RESUELTO', 'CERRADO') ORDER BY codigo", Ticket::desde, tecnicoCi);
    }

    /** El siguiente código libre: TCK- más 7 dígitos, tomado de una secuencia para que dos correos no repitan. */
    public static String siguienteCodigo() {
        return Db.consultarUno("SELECT 'TCK-' || LPAD(nextval('seq_ticket')::text, 7, '0')", fila -> fila.getString(1))
                .orElseThrow();
    }

    public record Filtro(String estado, String prioridadCodigo, Long categoriaId, String tecnicoCi,
            String solicitanteCi, LocalDate desde, LocalDate hasta) {
    }

    /** Ordenados por el peso de su prioridad (1 = más urgente) y luego por fecha de creación. */
    public static List<Ticket> listarFiltrado(Filtro filtro, int limite, int desplazamiento) {
        Filtros filtros = filtros(filtro);
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket" + filtros.donde()
                + " ORDER BY (SELECT p.peso_nivel FROM prioridad p WHERE p.codigo = ticket.prioridad_codigo), "
                + "fecha_creacion, codigo LIMIT ? OFFSET ?", Ticket::desde, filtros.parametrosCon(limite, desplazamiento));
    }

    public static long contarFiltrado(Filtro filtro) {
        Filtros filtros = filtros(filtro);
        return Db.consultarUno("SELECT count(*) FROM ticket" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtros(Filtro filtro) {
        return new Filtros()
                .siHay(filtro.estado(), "estado = ?", filtro.estado())
                .siHay(filtro.prioridadCodigo(), "prioridad_codigo = ?", filtro.prioridadCodigo())
                .siHay(filtro.categoriaId(), "codigo IN (SELECT ticket_codigo FROM ticket_categoria WHERE categoria_id = ?)",
                        filtro.categoriaId())
                .siHay(filtro.tecnicoCi(), "tecnico_asignado_ci = ?", filtro.tecnicoCi())
                .siHay(filtro.solicitanteCi(), "solicitante_ci = ?", filtro.solicitanteCi())
                .siHay(filtro.desde(), "fecha_creacion::date >= ?", filtro.desde())
                .siHay(filtro.hasta(), "fecha_creacion::date <= ?", filtro.hasta());
    }

    /**
     * Tickets de una bandeja de CU6, por peso de su prioridad y antigüedad. {@code tecnicoCi} limita a los de ese
     * técnico; con nulo salen los de todos (solo tiene sentido en las bandejas generales).
     */
    public static List<Ticket> listarBandeja(String tipo, String tecnicoCi, int limite, int desplazamiento) {
        Filtros filtros = filtrosDeBandeja(tipo, tecnicoCi);
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket" + filtros.donde()
                + " ORDER BY (SELECT p.peso_nivel FROM prioridad p WHERE p.codigo = ticket.prioridad_codigo), "
                + "fecha_creacion, codigo LIMIT ? OFFSET ?", Ticket::desde, filtros.parametrosCon(limite, desplazamiento));
    }

    public static long contarBandeja(String tipo, String tecnicoCi) {
        Filtros filtros = filtrosDeBandeja(tipo, tecnicoCi);
        return Db.consultarUno("SELECT count(*) FROM ticket" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtrosDeBandeja(String tipo, String tecnicoCi) {
        Filtros filtros = new Filtros().siHay(tecnicoCi, "tecnico_asignado_ci = ?", tecnicoCi);
        return switch (tipo) {
            case "MIS_TICKETS" -> filtros.agregar("estado NOT IN ('RESUELTO', 'CERRADO')");
            case "POR_RESPONDER" -> filtros.agregar("estado = 'CLIENTE_ESPERANDO_RESPUESTA'");
            case "ESPERANDO_CLIENTE" -> filtros.agregar("estado = 'ESPERANDO_POR_CLIENTE'");
            case "SIN_ASIGNAR" -> filtros.agregar("estado = 'EN_ESPERA' AND tecnico_asignado_ci IS NULL");
            case "RESUELTOS" -> filtros.agregar("estado = 'RESUELTO'");
            // Con evento de SLA o ya consumido el 80 % de las horas de resolución de su prioridad.
            case "SLA_EN_RIESGO" -> filtros.agregar("estado NOT IN ('RESUELTO', 'CERRADO') AND ("
                    + "EXISTS (SELECT 1 FROM ticket_historial h WHERE h.ticket_codigo = ticket.codigo "
                    + "AND h.tipo_evento IN ('SLA_POR_VENCER', 'SLA_VENCIDO')) "
                    + "OR now() >= fecha_creacion + interval '1 hour' * (SELECT p.sla_horas_resolucion * 0.8::float8 "
                    + "FROM prioridad p WHERE p.codigo = ticket.prioridad_codigo))");
            default -> throw new IllegalArgumentException("Bandeja desconocida: " + tipo);
        };
    }

    public record FiltroMetricas(LocalDate desde, LocalDate hasta, Long categoriaId, String prioridadCodigo) {
    }

    /**
     * Lo que cada indicador de CU7 necesita de un ticket. {@code fechaAsignacion} es cuando el técnico actual recibió
     * el ticket (la de su asignación aprobada; la de creación si no hay) y {@code pausaSegundos} el tiempo en
     * ESPERANDO_POR_CLIENTE entre la asignación y la resolución.
     */
    public record FilaMetricas(String codigo, String estado, String tecnicoCi, OffsetDateTime fechaCreacion,
            OffsetDateTime fechaAsignacion, OffsetDateTime fechaRespuesta, OffsetDateTime fechaResuelto,
            int slaHoras, double pausaSegundos) {
    }

    /**
     * Los tickets creados en el periodo, con los datos para FRT y MTTR; solo los de {@code tecnicoCi} si no es nulo.
     * La pausa se arma con los mensajes: cada mensaje de SOPORTE abre una pausa (varios seguidos son una sola) y el
     * siguiente mensaje del CLIENTE la cierra; la que queda abierta se corta al resolver.
     */
    public static List<FilaMetricas> listarParaMetricas(FiltroMetricas filtro, String tecnicoCi) {
        Filtros filtros = new Filtros()
                .siHay(tecnicoCi, "t.tecnico_asignado_ci = ?", tecnicoCi)
                .siHay(filtro.desde(), "t.fecha_creacion::date >= ?", filtro.desde())
                .siHay(filtro.hasta(), "t.fecha_creacion::date <= ?", filtro.hasta())
                .siHay(filtro.categoriaId(),
                        "t.codigo IN (SELECT ticket_codigo FROM ticket_categoria WHERE categoria_id = ?)",
                        filtro.categoriaId())
                .siHay(filtro.prioridadCodigo(), "t.prioridad_codigo = ?", filtro.prioridadCodigo());
        return Db.consultar("SELECT t.codigo, t.estado, t.tecnico_asignado_ci, t.fecha_creacion, "
                + FECHA_DE_ASIGNACION + " AS fecha_asignacion, t.fecha_respuesta, t.fecha_resuelto, "
                + "pr.sla_horas_resolucion, " + PAUSA_EN_SEGUNDOS + " AS pausa_segundos "
                + "FROM ticket t JOIN prioridad pr ON pr.codigo = t.prioridad_codigo" + filtros.donde()
                + " ORDER BY t.fecha_creacion, t.codigo",
                fila -> new FilaMetricas(fila.getString("codigo"), fila.getString("estado"),
                        fila.getString("tecnico_asignado_ci"),
                        fila.getObject("fecha_creacion", OffsetDateTime.class),
                        fila.getObject("fecha_asignacion", OffsetDateTime.class),
                        fila.getObject("fecha_respuesta", OffsetDateTime.class),
                        fila.getObject("fecha_resuelto", OffsetDateTime.class),
                        fila.getInt("sla_horas_resolucion"), fila.getDouble("pausa_segundos")),
                filtros.parametros());
    }

    // ---------------------------------------------------------------- cierre automático y reportes (CU8)

    public static List<String> listarCodigosResueltosAntesDe(OffsetDateTime limite) {
        return Db.consultar("SELECT codigo FROM ticket WHERE estado = 'RESUELTO' AND fecha_resuelto < ? "
                + "ORDER BY codigo", fila -> fila.getString(1), limite);
    }

    /** Por qué dato se agrupan los tickets; las categorías y prioridades inactivas solo salen si se piden. */
    public enum Agrupacion {
        TECNICO("t.tecnico_asignado_ci", "", null),
        SOLICITANTE("t.solicitante_ci", "", null),
        CATEGORIA("tc.categoria_id", " JOIN ticket_categoria tc ON tc.ticket_codigo = t.codigo "
                + "JOIN categoria c ON c.id = tc.categoria_id", "c.activo"),
        PRIORIDAD("t.prioridad_codigo", " JOIN prioridad p ON p.codigo = t.prioridad_codigo", "p.activo");

        private final String columna;
        private final String union;
        private final String soloActivas;

        Agrupacion(String columna, String union, String soloActivas) {
            this.columna = columna;
            this.union = union;
            this.soloActivas = soloActivas;
        }
    }

    /** {@code clave} es nula para los tickets sin técnico. */
    public record ConteoPorEstado(Object clave, String estado, long cantidad) {
    }

    /** Con {@code claves} nulo entran todos los grupos (en categorías y prioridades, los activos). */
    public static List<ConteoPorEstado> contarPorEstado(Agrupacion agrupacion, FiltroMetricas filtro,
            List<?> claves) {
        Filtros filtros = new Filtros()
                .siHay(filtro.desde(), "t.fecha_creacion::date >= ?", filtro.desde())
                .siHay(filtro.hasta(), "t.fecha_creacion::date <= ?", filtro.hasta())
                .siHay(filtro.categoriaId(),
                        "t.codigo IN (SELECT ticket_codigo FROM ticket_categoria WHERE categoria_id = ?)",
                        filtro.categoriaId())
                .siHay(filtro.prioridadCodigo(), "t.prioridad_codigo = ?", filtro.prioridadCodigo());
        if (claves != null) {
            filtros.agregar(agrupacion.columna + " IN (" + String.join(", ", Collections.nCopies(claves.size(), "?"))
                    + ")", claves.toArray());
        } else if (agrupacion.soloActivas != null) {
            filtros.agregar(agrupacion.soloActivas);
        }
        return Db.consultar("SELECT " + agrupacion.columna + " AS clave, t.estado, count(*) AS cantidad FROM ticket t"
                + agrupacion.union + filtros.donde() + " GROUP BY 1, 2",
                fila -> new ConteoPorEstado(fila.getObject("clave"), fila.getString("estado"),
                        fila.getLong("cantidad")),
                filtros.parametros());
    }

    public record FiltroCierre(LocalDate desde, LocalDate hasta, String tecnicoCi, Long categoriaId,
            String prioridadCodigo) {
    }

    /**
     * Un ticket cerrado. {@code mensajeDeCierre} es el del evento CIERRE (nulo si no lo hubo) y {@code categorias}
     * sus nombres separados por coma.
     */
    public record FilaCierre(String codigo, String asunto, String tecnicoCi, String prioridadCodigo,
            String categorias, OffsetDateTime fechaAsignacion, OffsetDateTime fechaResuelto,
            OffsetDateTime fechaCierre, boolean automatico, String mensajeDeCierre, int reaperturas, int slaHoras,
            double pausaSegundos) {
    }

    /** Los tickets cerrados en el periodo, del más reciente al más antiguo. */
    public static List<FilaCierre> listarCierres(FiltroCierre filtro) {
        Filtros filtros = filtrosDeCierre(filtro).agregar("t.estado = 'CERRADO'")
                .siHay(filtro.desde(), "t.fecha_cierre::date >= ?", filtro.desde())
                .siHay(filtro.hasta(), "t.fecha_cierre::date <= ?", filtro.hasta());
        return Db.consultar("SELECT t.codigo, t.asunto, t.tecnico_asignado_ci, t.prioridad_codigo, "
                + "(SELECT string_agg(c.nombre, ', ' ORDER BY c.nombre) FROM ticket_categoria tc "
                + "JOIN categoria c ON c.id = tc.categoria_id WHERE tc.ticket_codigo = t.codigo) AS categorias, "
                + FECHA_DE_ASIGNACION + " AS fecha_asignacion, t.fecha_resuelto, t.fecha_cierre, "
                + "EXISTS (SELECT 1 FROM ticket_historial h WHERE h.ticket_codigo = t.codigo "
                + "AND h.tipo_evento = 'CIERRE_AUTOMATICO') AS automatico, "
                + "(SELECT h.mensaje FROM ticket_historial h WHERE h.ticket_codigo = t.codigo "
                + "AND h.tipo_evento = 'CIERRE' ORDER BY h.id DESC LIMIT 1) AS mensaje_de_cierre, "
                + "(SELECT count(*) FROM ticket_historial h WHERE h.ticket_codigo = t.codigo "
                + "AND h.tipo_evento = 'TICKET_REABIERTO') AS reaperturas, "
                + "pr.sla_horas_resolucion, " + PAUSA_EN_SEGUNDOS + " AS pausa_segundos "
                + "FROM ticket t JOIN prioridad pr ON pr.codigo = t.prioridad_codigo" + filtros.donde()
                + " ORDER BY t.fecha_cierre DESC, t.codigo DESC",
                fila -> new FilaCierre(fila.getString("codigo"), fila.getString("asunto"),
                        fila.getString("tecnico_asignado_ci"), fila.getString("prioridad_codigo"),
                        fila.getString("categorias"), fila.getObject("fecha_asignacion", OffsetDateTime.class),
                        fila.getObject("fecha_resuelto", OffsetDateTime.class),
                        fila.getObject("fecha_cierre", OffsetDateTime.class), fila.getBoolean("automatico"),
                        fila.getString("mensaje_de_cierre"), fila.getInt("reaperturas"),
                        fila.getInt("sla_horas_resolucion"), fila.getDouble("pausa_segundos")),
                filtros.parametros());
    }

    /** Los que hoy están en RESUELTO, sin importar el periodo. */
    public static long contarPendientesDeCierre(FiltroCierre filtro) {
        Filtros filtros = filtrosDeCierre(filtro).agregar("t.estado = 'RESUELTO'");
        return Db.consultarUno("SELECT count(*) FROM ticket t" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtrosDeCierre(FiltroCierre filtro) {
        return new Filtros()
                .siHay(filtro.tecnicoCi(), "t.tecnico_asignado_ci = ?", filtro.tecnicoCi())
                .siHay(filtro.categoriaId(),
                        "t.codigo IN (SELECT ticket_codigo FROM ticket_categoria WHERE categoria_id = ?)",
                        filtro.categoriaId())
                .siHay(filtro.prioridadCodigo(), "t.prioridad_codigo = ?", filtro.prioridadCodigo());
    }

    public static long contarAbiertosDe(String tecnicoCi) {
        return Db.consultarUno("SELECT count(*) FROM ticket WHERE tecnico_asignado_ci = ? "
                + "AND estado NOT IN ('RESUELTO', 'CERRADO')", fila -> fila.getLong(1), tecnicoCi).orElse(0L);
    }

    /** FRT: horas promedio hasta la primera respuesta; de un técnico, o de todo el equipo si {@code tecnicoCi} es nulo. */
    public static Optional<Double> promedioHorasHastaRespuesta(String tecnicoCi) {
        return promedioDeHoras("fecha_respuesta", tecnicoCi);
    }

    /** MTTR: horas promedio hasta la resolución; de un técnico, o de todo el equipo si {@code tecnicoCi} es nulo. */
    public static Optional<Double> promedioHorasHastaResolucion(String tecnicoCi) {
        return promedioDeHoras("fecha_resuelto", tecnicoCi);
    }

    private static Optional<Double> promedioDeHoras(String columnaFinal, String tecnicoCi) {
        Filtros filtros = new Filtros().agregar(columnaFinal + " IS NOT NULL")
                .siHay(tecnicoCi, "tecnico_asignado_ci = ?", tecnicoCi);
        return Db.consultarUno("SELECT avg(extract(epoch FROM (" + columnaFinal + " - fecha_creacion)) / 3600.0) "
                + "FROM ticket" + filtros.donde(), fila -> {
                    double promedio = fila.getDouble(1);
                    return fila.wasNull() ? Optional.<Double>empty() : Optional.of(promedio);
                }, filtros.parametros()).flatMap(promedio -> promedio);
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
