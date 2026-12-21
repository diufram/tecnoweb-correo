package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioCategoria {
    private static final String COLUMNAS = "usuario_ci, categoria_id, asignado_en";

    private String usuarioCi;
    private Usuario usuario;
    private Long categoriaId;
    private Categoria categoria;
    private OffsetDateTime asignadoEn;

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

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
        this.categoria = null;
    }

    public Categoria getCategoria() {
        if (categoria == null && categoriaId != null) {
            categoria = Categoria.buscarPorId(categoriaId).orElse(null);
        }
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
        this.categoriaId = categoria == null ? null : categoria.getId();
    }

    public OffsetDateTime getAsignadoEn() {
        return asignadoEn;
    }

    public void setAsignadoEn(OffsetDateTime asignadoEn) {
        this.asignadoEn = asignadoEn;
    }

    public static Optional<UsuarioCategoria> buscarPorId(String usuarioCi, Long categoriaId) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario_categoria WHERE usuario_ci = ? AND categoria_id = ?", UsuarioCategoria::desde, usuarioCi, categoriaId);
    }

    public static List<UsuarioCategoria> listarPorUsuario(String usuarioCi) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_categoria WHERE usuario_ci = ? ORDER BY categoria_id",
                UsuarioCategoria::desde, usuarioCi);
    }

    public static List<UsuarioCategoria> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_categoria ORDER BY usuario_ci, categoria_id", UsuarioCategoria::desde);
    }

    public UsuarioCategoria crear() {
        return Db.consultarUno(
                "INSERT INTO usuario_categoria (usuario_ci, categoria_id, asignado_en) "
                        + "VALUES (?, ?, COALESCE(?, now())) RETURNING " + COLUMNAS,
                UsuarioCategoria::desde,
                usuarioCi,
                categoriaId,
                asignadoEn)
                .orElseThrow();
    }

    public UsuarioCategoria actualizar() {
        return Db.consultarUno(
                "UPDATE usuario_categoria SET asignado_en = ? WHERE usuario_ci = ? AND categoria_id = ? RETURNING " + COLUMNAS,
                UsuarioCategoria::desde,
                asignadoEn,
                usuarioCi,
                categoriaId)
                .orElseThrow(() -> new IllegalStateException("No existe UsuarioCategoria para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM usuario_categoria WHERE usuario_ci = ? AND categoria_id = ?", usuarioCi, categoriaId) > 0;
    }

    private static UsuarioCategoria desde(ResultSet fila) throws SQLException {
        UsuarioCategoria usuarioCategoria = new UsuarioCategoria();
        usuarioCategoria.setUsuarioCi(fila.getString("usuario_ci"));
        usuarioCategoria.setCategoriaId(fila.getObject("categoria_id", Long.class));
        usuarioCategoria.setAsignadoEn(fila.getObject("asignado_en", OffsetDateTime.class));
        return usuarioCategoria;
    }
}
