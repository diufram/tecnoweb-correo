package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Usuario {
    public static final int CI_MAX = 20;
    public static final int NOMBRE_MAX = 100;
    public static final int APELLIDO_MAX = 100;
    public static final int CORREO_MAX = 150;
    public static final int CI_MIN = 5;
    public static final int NOMBRE_MIN = 2;
    public static final int APELLIDO_MIN = 2;
    public static final int CORREO_MIN = 5;
    public static final int CONTRASENIA_MIN = 6;
    public static final int CONTRASENIA_MAX = 50;

    private static final String COLUMNAS = "ci, rol_codigo, nombre, apellido, correo, contrasenia, sesion, activo, fecha_creacion, fecha_actualizacion";

    private String ci;
    private String rolCodigo;
    private Rol rol;
    private String nombre;
    private String apellido;
    private String correo;
    private String contrasenia;
    private boolean sesion = false;
    private boolean activo = true;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public String getCi() {
        return ci;
    }

    public void setCi(String ci) {
        this.ci = ci;
    }

    public String getRolCodigo() {
        return rolCodigo;
    }

    public void setRolCodigo(String rolCodigo) {
        this.rolCodigo = rolCodigo;
        this.rol = null;
    }

    public Rol getRol() {
        if (rol == null && rolCodigo != null) {
            rol = Rol.buscarPorCodigo(rolCodigo).orElse(null);
        }
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
        this.rolCodigo = rol == null ? null : rol.getCodigo();
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasenia() {
        return contrasenia;
    }

    public void setContrasenia(String contrasenia) {
        this.contrasenia = contrasenia;
    }

    public boolean isSesion() {
        return sesion;
    }

    public void setSesion(boolean sesion) {
        this.sesion = sesion;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(OffsetDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public static Optional<Usuario> buscarPorCi(String ci) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario WHERE ci = ?", Usuario::desde, ci);
    }

    public static List<Usuario> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario ORDER BY ci", Usuario::desde);
    }

    public record Filtro(String rolCodigo, Boolean activo, Long categoriaId, String prioridadCodigo, String buscar) {
    }

    public static List<Usuario> listarFiltrado(Filtro filtro, int limite, int desplazamiento) {
        List<Object> parametros = new ArrayList<>();
        String condiciones = condiciones(filtro, parametros);
        parametros.add(limite);
        parametros.add(desplazamiento);
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario" + condiciones + " ORDER BY ci LIMIT ? OFFSET ?",
                Usuario::desde, parametros.toArray());
    }

    public static long contarFiltrado(Filtro filtro) {
        List<Object> parametros = new ArrayList<>();
        String condiciones = condiciones(filtro, parametros);
        return Db.consultarUno("SELECT count(*) FROM usuario" + condiciones, fila -> fila.getLong(1),
                parametros.toArray()).orElse(0L);
    }

    public static long contarActivosPorRol(String rolCodigo) {
        return Db.consultarUno("SELECT count(*) FROM usuario WHERE activo = TRUE AND rol_codigo = ?",
                fila -> fila.getLong(1), rolCodigo).orElse(0L);
    }

    private static String condiciones(Filtro filtro, List<Object> parametros) {
        List<String> condiciones = new ArrayList<>();
        if (filtro.rolCodigo() != null) {
            condiciones.add("rol_codigo = ?");
            parametros.add(filtro.rolCodigo());
        }
        if (filtro.activo() != null) {
            condiciones.add("activo = ?");
            parametros.add(filtro.activo());
        }
        if (filtro.categoriaId() != null) {
            condiciones.add("ci IN (SELECT usuario_ci FROM usuario_categoria WHERE categoria_id = ?)");
            parametros.add(filtro.categoriaId());
        }
        if (filtro.prioridadCodigo() != null) {
            condiciones.add("ci IN (SELECT usuario_ci FROM usuario_prioridad WHERE prioridad_codigo = ?)");
            parametros.add(filtro.prioridadCodigo());
        }
        if (filtro.buscar() != null) {
            condiciones.add("(LOWER(nombre) LIKE ? OR LOWER(apellido) LIKE ? OR LOWER(ci) LIKE ? OR LOWER(correo) LIKE ?)");
            String patron = "%" + filtro.buscar().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            for (int i = 0; i < 4; i++) {
                parametros.add(patron);
            }
        }
        return condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
    }

    /** Cuántas de las categorías del ticket cubre un candidato. */
    public record Cobertura(String ci, int categoriasCubiertas) {
    }

    /**
     * Los usuarios activos de ese rol que atienden la prioridad y al menos una de las categorías, con cuántas cubren.
     * Quien no tiene la prioridad o ninguna de las categorías no aparece.
     */
    public static List<Cobertura> candidatosParaTicket(String rolCodigo, String prioridadCodigo, List<Long> categoriaIds) {
        String marcas = String.join(", ", java.util.Collections.nCopies(categoriaIds.size(), "?"));
        List<Object> parametros = new ArrayList<>();
        parametros.add(prioridadCodigo);
        parametros.addAll(categoriaIds);
        parametros.add(rolCodigo);
        return Db.consultar("SELECT u.ci, count(uc.categoria_id) AS cubiertas FROM usuario u "
                + "JOIN usuario_prioridad up ON up.usuario_ci = u.ci AND up.prioridad_codigo = ? "
                + "JOIN usuario_categoria uc ON uc.usuario_ci = u.ci AND uc.categoria_id IN (" + marcas + ") "
                + "WHERE u.activo = TRUE AND u.rol_codigo = ? GROUP BY u.ci ORDER BY u.ci",
                fila -> new Cobertura(fila.getString("ci"), fila.getInt("cubiertas")), parametros.toArray());
    }

    /** Si el usuario atiende la prioridad y al menos una de las categorías. */
    public static boolean atiende(String ci, String prioridadCodigo, List<Long> categoriaIds) {
        String marcas = String.join(", ", java.util.Collections.nCopies(categoriaIds.size(), "?"));
        List<Object> parametros = new ArrayList<>();
        parametros.add(ci);
        parametros.add(prioridadCodigo);
        parametros.add(ci);
        parametros.addAll(categoriaIds);
        return Db.consultarUno("SELECT EXISTS (SELECT 1 FROM usuario_prioridad WHERE usuario_ci = ? "
                + "AND prioridad_codigo = ?) AND EXISTS (SELECT 1 FROM usuario_categoria WHERE usuario_ci = ? "
                + "AND categoria_id IN (" + marcas + "))", fila -> fila.getBoolean(1), parametros.toArray())
                .orElse(false);
    }

    public static List<Usuario> listarActivosPorRol(String rolCodigo) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario WHERE activo = TRUE AND rol_codigo = ? ORDER BY ci",
                Usuario::desde, rolCodigo);
    }

    /** El director de respaldo: el activo más antiguo. */
    public static Optional<Usuario> primerActivoPorRol(String rolCodigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario WHERE activo = TRUE AND rol_codigo = ? "
                + "ORDER BY fecha_creacion, ci LIMIT 1", Usuario::desde, rolCodigo);
    }

    public static Optional<Usuario> buscarPorCorreo(String correo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario WHERE LOWER(correo) = LOWER(?)", Usuario::desde, correo);
    }

    public static boolean existePorCi(String ci) {
        return Db.consultarUno("SELECT EXISTS (SELECT 1 FROM usuario WHERE ci = ?)", fila -> fila.getBoolean(1), ci)
                .orElse(false);
    }

    public static boolean existePorCorreo(String correo) {
        return Db.consultarUno("SELECT EXISTS (SELECT 1 FROM usuario WHERE LOWER(correo) = LOWER(?))",
                fila -> fila.getBoolean(1), correo).orElse(false);
    }

    public Usuario crear() {
        return Db.consultarUno(
                "INSERT INTO usuario (ci, rol_codigo, nombre, apellido, correo, contrasenia, sesion, activo, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Usuario::desde,
                ci,
                rolCodigo,
                nombre,
                apellido,
                correo,
                contrasenia,
                sesion,
                activo)
                .orElseThrow();
    }

    public Usuario actualizar() {
        return Db.consultarUno(
                "UPDATE usuario SET rol_codigo = ?, nombre = ?, apellido = ?, correo = ?, contrasenia = ?, sesion = ?, activo = ?, fecha_actualizacion = now() WHERE ci = ? RETURNING " + COLUMNAS,
                Usuario::desde,
                rolCodigo,
                nombre,
                apellido,
                correo,
                contrasenia,
                sesion,
                activo,
                ci)
                .orElseThrow(() -> new IllegalStateException("No existe Usuario para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM usuario WHERE ci = ?", ci) > 0;
    }

    private static Usuario desde(ResultSet fila) throws SQLException {
        Usuario usuario = new Usuario();
        usuario.setCi(fila.getString("ci"));
        usuario.setRolCodigo(fila.getString("rol_codigo"));
        usuario.setNombre(fila.getString("nombre"));
        usuario.setApellido(fila.getString("apellido"));
        usuario.setCorreo(fila.getString("correo"));
        usuario.setContrasenia(fila.getString("contrasenia"));
        usuario.setSesion(fila.getBoolean("sesion"));
        usuario.setActivo(fila.getBoolean("activo"));
        usuario.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        usuario.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return usuario;
    }
}
