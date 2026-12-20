package com.tecnoweb.correo.core.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class Db {
    private static final ThreadLocal<Connection> conexionDeLaTransaccion = new ThreadLocal<>();
    private static ConexionBd conexion;

    private Db() {
    }

    public static void iniciar(ConexionBd conexionReutilizable) {
        conexion = conexionReutilizable;
    }

    public static <T> List<T> consultar(String sql, Mapeador<T> mapeador, Object... parametros) {
        return conConexion(enlace -> {
            try (PreparedStatement sentencia = preparar(enlace, sql, parametros);
                    ResultSet filas = sentencia.executeQuery()) {
                List<T> resultado = new ArrayList<>();
                while (filas.next()) {
                    resultado.add(mapeador.mapear(filas));
                }
                return resultado;
            }
        });
    }

    public static <T> Optional<T> consultarUno(String sql, Mapeador<T> mapeador, Object... parametros) {
        return consultar(sql, mapeador, parametros).stream().findFirst();
    }

    public static int ejecutar(String sql, Object... parametros) {
        return conConexion(enlace -> {
            try (PreparedStatement sentencia = preparar(enlace, sql, parametros)) {
                return sentencia.executeUpdate();
            }
        });
    }

    public static <T> T transaccion(Supplier<T> trabajo) {
        if (conexionDeLaTransaccion.get() != null) {
            return trabajo.get();
        }
        try (Connection enlace = conexion.abrir()) {
            enlace.setAutoCommit(false);
            conexionDeLaTransaccion.set(enlace);
            try {
                T resultado = trabajo.get();
                enlace.commit();
                return resultado;
            } catch (RuntimeException ex) {
                enlace.rollback();
                throw ex;
            } finally {
                conexionDeLaTransaccion.remove();
            }
        } catch (SQLException ex) {
            throw ErrorBaseDatos.desde(ex);
        }
    }

    private static <T> T conConexion(OperacionJdbc<T> operacion) {
        Connection enTransaccion = conexionDeLaTransaccion.get();
        try {
            if (enTransaccion != null) {
                return operacion.ejecutar(enTransaccion);
            }
            try (Connection enlace = conexion.abrir()) {
                return operacion.ejecutar(enlace);
            }
        } catch (SQLException ex) {
            throw ErrorBaseDatos.desde(ex);
        }
    }

    private static PreparedStatement preparar(Connection enlace, String sql, Object[] parametros)
            throws SQLException {
        PreparedStatement sentencia = enlace.prepareStatement(sql);
        for (int posicion = 0; posicion < parametros.length; posicion++) {
            sentencia.setObject(posicion + 1, parametros[posicion]);
        }
        return sentencia;
    }

    @FunctionalInterface
    private interface OperacionJdbc<T> {
        T ejecutar(Connection enlace) throws SQLException;
    }
}
