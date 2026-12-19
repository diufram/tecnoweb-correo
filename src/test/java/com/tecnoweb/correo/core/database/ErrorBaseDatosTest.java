package com.tecnoweb.correo.core.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.persistence.PersistenceException;
import java.net.ConnectException;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import org.junit.jupiter.api.Test;

class ErrorBaseDatosTest {
    @Test
    void clasificaLosErroresDeIntegridadPorSuCodigoSql() {
        assertEquals(ErrorBaseDatos.Tipo.DATO_DUPLICADO, clasificar("23505"));
        assertEquals(ErrorBaseDatos.Tipo.REFERENCIA_INVALIDA, clasificar("23503"));
        assertEquals(ErrorBaseDatos.Tipo.DATO_OBLIGATORIO, clasificar("23502"));
    }

    @Test
    void clasificaLosErroresDeDatos() {
        assertEquals(ErrorBaseDatos.Tipo.DATO_DEMASIADO_LARGO, clasificar("22001"));
        assertEquals(ErrorBaseDatos.Tipo.DATO_INVALIDO, clasificar("22P02"));
        assertEquals(ErrorBaseDatos.Tipo.DATO_INVALIDO, clasificar("23514"));
    }

    @Test
    void clasificaComoRecuperablesLosFallosDeConexionConcurrenciaYTiempo() {
        assertEquals(ErrorBaseDatos.Tipo.CONEXION, clasificar("08006"));
        assertEquals(ErrorBaseDatos.Tipo.CONEXION, clasificar("57P01"));
        assertEquals(ErrorBaseDatos.Tipo.CONCURRENCIA, clasificar("40P01"));
        assertEquals(ErrorBaseDatos.Tipo.TIEMPO_AGOTADO, clasificar("57014"));
        assertTrue(ErrorBaseDatos.Tipo.CONEXION.esReintentable());
        assertTrue(ErrorBaseDatos.Tipo.CONCURRENCIA.esReintentable());
        assertTrue(ErrorBaseDatos.Tipo.TIEMPO_AGOTADO.esReintentable());
    }

    @Test
    void reconoceUnaConexionCaidaAunqueNoHayaCodigoSql() {
        assertEquals(ErrorBaseDatos.Tipo.CONEXION,
                ErrorBaseDatos.clasificar(new PersistenceException(new ConnectException("rechazada"))));
        assertEquals(ErrorBaseDatos.Tipo.CONEXION,
                ErrorBaseDatos.clasificar(new PersistenceException(new SQLTransientConnectionException("pool agotado"))));
    }

    @Test
    void buscaElCodigoEnLaCadenaDeCausas() {
        PersistenceException envuelto = new PersistenceException(new RuntimeException(new SQLException("x", "23505")));

        assertEquals(ErrorBaseDatos.Tipo.DATO_DUPLICADO, ErrorBaseDatos.clasificar(envuelto));
    }

    @Test
    void loQueNoSeConoceQuedaComoDesconocidoYNoSeReintenta() {
        ErrorBaseDatos.Tipo tipo = clasificar("42P01");

        assertEquals(ErrorBaseDatos.Tipo.DESCONOCIDO, tipo);
        assertFalse(tipo.esReintentable());
    }

    @Test
    void ningunMensajeParaElUsuarioContieneTextoTecnicoDeLaBd() {
        for (ErrorBaseDatos.Tipo tipo : ErrorBaseDatos.Tipo.values()) {
            if (!tipo.esReintentable()) {
                assertFalse(tipo.getMensajeParaUsuario().toLowerCase().contains("sql"));
                assertFalse(tipo.getMensajeParaUsuario().toLowerCase().contains("constraint"));
            }
        }
    }

    private ErrorBaseDatos.Tipo clasificar(String estadoSql) {
        return ErrorBaseDatos.clasificar(new PersistenceException(new SQLException("detalle técnico", estadoSql)));
    }
}
