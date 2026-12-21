package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InteraccionBot {
    private static final String COLUMNAS = "id, usuario_ci, estado, fecha_creacion";

    private Long id;
    private String usuarioCi;
    private Usuario usuario;
    private String estado = "NO_RESUELTO";
    private OffsetDateTime fechaCreacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsuarioCi() {
        return usuarioCi;
    }

    public void setUsuarioCi(String usuarioCi) {
        this.usuarioCi = usuarioCi;
        this.usuario = null;
    }

    public Usuario getUsuario() {
        if (usuario == null && usuarioCi != null) {
            usuario = Usuario.buscarPorCi(usuarioCi).orElse(null);
        }
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        this.usuarioCi = usuario == null ? null : usuario.getCi();
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public static Optional<InteraccionBot> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM interaccion_bot WHERE id = ?", InteraccionBot::desde, id);
    }

    public static Optional<InteraccionBot> buscarUltimaDeUsuario(String usuarioCi) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM interaccion_bot WHERE usuario_ci = ? "
                + "ORDER BY fecha_creacion DESC, id DESC LIMIT 1", InteraccionBot::desde, usuarioCi);
    }

    /** Lee la conversación y bloquea su fila hasta el fin de la transacción, para serializar los mensajes. */
    public static Optional<InteraccionBot> bloquearPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM interaccion_bot WHERE id = ? FOR UPDATE",
                InteraccionBot::desde, id);
    }

    /**
     * Pasa a RESUELTO las conversaciones abiertas cuyo último mensaje es del bot y tiene fecha anterior a
     * {@code limite}. Devuelve cuántas cerró.
     */
    public static int cerrarInactivas(OffsetDateTime limite) {
        return Db.ejecutar("UPDATE interaccion_bot b SET estado = 'RESUELTO' WHERE b.estado = 'NO_RESUELTO' "
                + "AND (SELECT m.origen FROM interaccion_mensaje m WHERE m.interaccion_bot_id = b.id "
                + "ORDER BY m.orden DESC LIMIT 1) = 'BOT' "
                + "AND (SELECT max(m.fecha_creacion) FROM interaccion_mensaje m WHERE m.interaccion_bot_id = b.id) < ?",
                limite);
    }

    public record FiltroAuditoria(String estado, String usuarioCi, LocalDate desde, LocalDate hasta) {
    }

    /** Una conversación con la cantidad de mensajes que tiene. */
    public record Resumen(InteraccionBot conversacion, int mensajes) {
    }

    /** Las más recientes primero. */
    public static List<Resumen> listarAuditoria(FiltroAuditoria filtro, int limite, int desplazamiento) {
        Filtros filtros = filtrosDeAuditoria(filtro);
        return Db.consultar("SELECT " + COLUMNAS + ", (SELECT count(*) FROM interaccion_mensaje m "
                + "WHERE m.interaccion_bot_id = interaccion_bot.id) AS mensajes FROM interaccion_bot" + filtros.donde()
                + " ORDER BY fecha_creacion DESC, id DESC LIMIT ? OFFSET ?",
                fila -> new Resumen(desde(fila), fila.getInt("mensajes")),
                filtros.parametrosCon(limite, desplazamiento));
    }

    public static long contarAuditoria(FiltroAuditoria filtro) {
        Filtros filtros = filtrosDeAuditoria(filtro);
        return Db.consultarUno("SELECT count(*) FROM interaccion_bot" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtrosDeAuditoria(FiltroAuditoria filtro) {
        return new Filtros()
                .siHay(filtro.estado(), "estado = ?", filtro.estado())
                .siHay(filtro.usuarioCi(), "usuario_ci = ?", filtro.usuarioCi())
                .siHay(filtro.desde(), "fecha_creacion::date >= ?", filtro.desde())
                .siHay(filtro.hasta(), "fecha_creacion::date <= ?", filtro.hasta());
    }

    /** Las conversaciones creadas en el periodo, contadas por estado. */
    public static Map<String, Long> contarPorEstado(LocalDate desde, LocalDate hasta) {
        Map<String, Long> conteo = new HashMap<>();
        Db.consultar("SELECT estado, count(*) FROM interaccion_bot WHERE fecha_creacion::date BETWEEN ? AND ? "
                + "GROUP BY estado", fila -> conteo.put(fila.getString(1), fila.getLong(2)), desde, hasta);
        return conteo;
    }

    /** Los mensajes que respondió el bot en las conversaciones creadas en el periodo. */
    public static long contarRespuestasDelBot(LocalDate desde, LocalDate hasta) {
        return Db.consultarUno("SELECT count(*) FROM interaccion_mensaje m JOIN interaccion_bot i "
                + "ON i.id = m.interaccion_bot_id WHERE m.origen = 'BOT' AND i.fecha_creacion::date BETWEEN ? AND ?",
                fila -> fila.getLong(1), desde, hasta).orElse(0L);
    }

    public static List<InteraccionBot> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM interaccion_bot ORDER BY id", InteraccionBot::desde);
    }

    public InteraccionBot crear() {
        return Db.consultarUno(
                "INSERT INTO interaccion_bot (usuario_ci, estado, fecha_creacion) "
                        + "VALUES (?, ?, now()) RETURNING " + COLUMNAS,
                InteraccionBot::desde,
                usuarioCi,
                estado)
                .orElseThrow();
    }

    public InteraccionBot actualizar() {
        return Db.consultarUno(
                "UPDATE interaccion_bot SET usuario_ci = ?, estado = ? WHERE id = ? RETURNING " + COLUMNAS,
                InteraccionBot::desde,
                usuarioCi,
                estado,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe InteraccionBot para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM interaccion_bot WHERE id = ?", id) > 0;
    }

    private static InteraccionBot desde(ResultSet fila) throws SQLException {
        InteraccionBot interaccionBot = new InteraccionBot();
        interaccionBot.setId(fila.getObject("id", Long.class));
        interaccionBot.setUsuarioCi(fila.getString("usuario_ci"));
        interaccionBot.setEstado(fila.getString("estado"));
        interaccionBot.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        return interaccionBot;
    }
}
