package com.tecnoweb.correo.core.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.persistence.PersistenceException;
import java.net.ConnectException;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import org.junit.jupiter.api.Test;

class ClasificadorErrorBdTest {
    private final ClasificadorErrorBd clasificador = new ClasificadorErrorBd();

    @Test
    void clasificaLosErroresDeIntegridadPorSuCodigoSql() {
        assertEquals(TipoErrorBd.DATO_DUPLICADO, clasificar("23505"));
        assertEquals(TipoErrorBd.REFERENCIA_INVALIDA, clasificar("23503"));
        assertEquals(TipoErrorBd.DATO_OBLIGATORIO, clasificar("23502"));
    }

    @Test
    void clasificaLosErroresDeDatos() {
        assertEquals(TipoErrorBd.DATO_DEMASIADO_LARGO, clasificar("22001"));
        assertEquals(TipoErrorBd.DATO_INVALIDO, clasificar("22P02"));
        assertEquals(TipoErrorBd.DATO_INVALIDO, clasificar("23514"));
    }

    @Test
    void clasificaComoRecuperablesLosFallosDeConexionConcurrenciaYTiempo() {
        assertEquals(TipoErrorBd.CONEXION, clasificar("08006"));
        assertEquals(TipoErrorBd.CONEXION, clasificar("57P01"));
        assertEquals(TipoErrorBd.CONCURRENCIA, clasificar("40P01"));
        assertEquals(TipoErrorBd.TIEMPO_AGOTADO, clasificar("57014"));
        assertTrue(TipoErrorBd.CONEXION.esRecuperable());
        assertTrue(TipoErrorBd.CONCURRENCIA.esRecuperable());
        assertTrue(TipoErrorBd.TIEMPO_AGOTADO.esRecuperable());
    }

    @Test
    void reconoceUnaConexionCaidaAunqueNoHayaCodigoSql() {
        assertEquals(TipoErrorBd.CONEXION,
                clasificador.clasificar(new PersistenceException(new ConnectException("rechazada"))));
        assertEquals(TipoErrorBd.CONEXION,
                clasificador.clasificar(new PersistenceException(new SQLTransientConnectionException("pool agotado"))));
    }

    @Test
    void buscaElCodigoEnLaCadenaDeCausas() {
        PersistenceException envuelto = new PersistenceException(new RuntimeException(new SQLException("x", "23505")));

        assertEquals(TipoErrorBd.DATO_DUPLICADO, clasificador.clasificar(envuelto));
    }

    @Test
    void loQueNoSeConoceQuedaComoDesconocidoYNoSeReintenta() {
        TipoErrorBd tipo = clasificar("42P01");

        assertEquals(TipoErrorBd.DESCONOCIDO, tipo);
        assertFalse(tipo.esRecuperable());
    }

    @Test
    void ningunMensajeParaElUsuarioContieneTextoTecnicoDeLaBd() {
        for (TipoErrorBd tipo : TipoErrorBd.values()) {
            if (!tipo.esRecuperable()) {
                assertFalse(tipo.getMensajeParaUsuario().toLowerCase().contains("sql"));
                assertFalse(tipo.getMensajeParaUsuario().toLowerCase().contains("constraint"));
            }
        }
    }

    private TipoErrorBd clasificar(String estadoSql) {
        return clasificador.clasificar(new PersistenceException(new SQLException("detalle técnico", estadoSql)));
    }
}
