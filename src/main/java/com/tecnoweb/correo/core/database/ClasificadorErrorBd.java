package com.tecnoweb.correo.core.database;

import java.net.ConnectException;
import java.net.SocketException;
import java.sql.SQLException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLTransientConnectionException;
import org.hibernate.exception.JDBCConnectionException;

public class ClasificadorErrorBd {
    private static final String MENSAJE_SIN_CONEXION_DISPONIBLE = "Unable to acquire JDBC Connection";

    public TipoErrorBd clasificar(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            TipoErrorBd tipo = clasificarEslabon(actual);
            if (tipo != TipoErrorBd.DESCONOCIDO) {
                return tipo;
            }
        }
        return TipoErrorBd.DESCONOCIDO;
    }

    private TipoErrorBd clasificarEslabon(Throwable eslabon) {
        if (esFalloDeConexion(eslabon)) {
            return TipoErrorBd.CONEXION;
        }
        if (eslabon instanceof SQLException sql && sql.getSQLState() != null) {
            return clasificarPorEstadoSql(sql.getSQLState());
        }
        return TipoErrorBd.DESCONOCIDO;
    }

    private TipoErrorBd clasificarPorEstadoSql(String estado) {
        return switch (estado) {
            case "23505" -> TipoErrorBd.DATO_DUPLICADO;
            case "23503" -> TipoErrorBd.REFERENCIA_INVALIDA;
            case "23502" -> TipoErrorBd.DATO_OBLIGATORIO;
            case "22001" -> TipoErrorBd.DATO_DEMASIADO_LARGO;
            case "23514", "22003", "22P02", "22007", "22008" -> TipoErrorBd.DATO_INVALIDO;
            case "40001", "40P01" -> TipoErrorBd.CONCURRENCIA;
            case "57014" -> TipoErrorBd.TIEMPO_AGOTADO;
            case "57P01", "57P02", "57P03" -> TipoErrorBd.CONEXION;
            default -> estado.startsWith("08") ? TipoErrorBd.CONEXION : TipoErrorBd.DESCONOCIDO;
        };
    }

    private boolean esFalloDeConexion(Throwable error) {
        return error instanceof JDBCConnectionException
                || error instanceof SQLTransientConnectionException
                || error instanceof SQLNonTransientConnectionException
                || error instanceof ConnectException
                || error instanceof SocketException
                || (error.getMessage() != null && error.getMessage().contains(MENSAJE_SIN_CONEXION_DISPONIBLE));
    }
}
