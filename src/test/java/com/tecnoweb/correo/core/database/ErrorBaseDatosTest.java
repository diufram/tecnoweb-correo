package com.tecnoweb.correo.core.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
                ErrorBaseDatos.clasificar(new RuntimeException(new ConnectException("rechazada"))));
        assertEquals(ErrorBaseDatos.Tipo.CONEXION,
                ErrorBaseDatos.clasificar(new RuntimeException(new SQLTransientConnectionException("pool agotado"))));
    }

    @Test
    void buscaElCodigoEnLaCadenaDeCausas() {
        RuntimeException envuelto = new RuntimeException(new RuntimeException(new SQLException("x", "23505")));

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

    @Test
    void elLogNoConservaLosDatosDeLaFilaQueElMotorAgregaAlDetalle() {
        SQLException original = new SQLException("ERROR: null value in column \"nombre\" violates not-null constraint\n"
                + "  Detail: Failing row contains (5, t, $2a$12$hashSecreto, null).", "23502");

        ErrorBaseDatos error = ErrorBaseDatos.desde(original);

        assertEquals(ErrorBaseDatos.Tipo.DATO_OBLIGATORIO, error.getTipo());
        assertEquals("23502", ((SQLException) error.getCause()).getSQLState());
        assertTrue(error.getCause().getMessage().contains("violates not-null constraint"));
        assertTrue(error.getCause().getMessage().contains("Failing row contains (datos omitidos)"));
        assertFalse(error.getCause().getMessage().contains("hashSecreto"));
    }

    @Test
    void unErrorSinDatosDeFilaConservaSuCausaOriginal() {
        SQLException original = new SQLException("ERROR: duplicate key value violates unique constraint", "23505");

        assertSame(original, ErrorBaseDatos.desde(original).getCause());
    }

    @Test
    void describeUnFalloDeConexionConDestinoCausaYUbicacion() {
        ConfiguracionBd config = new ConfiguracionBd("localhost", "5432", "mesa_bd", "admin", "secreto123");
        RuntimeException error = new RuntimeException("falló", new ConnectException("Connection refused"));

        String mensaje = ErrorBaseDatos.describirFalloDeConexion(error, config);

        assertTrue(mensaje.contains("jdbc:postgresql://localhost:5432/mesa_bd"));
        assertTrue(mensaje.contains("usuario=admin"));
        assertFalse(mensaje.contains("secreto123"));
        assertTrue(mensaje.contains("ConnectException: Connection refused"));
        assertTrue(mensaje.contains("ErrorBaseDatosTest.java:"));
        assertTrue(mensaje.contains("DB_HOST"));
    }

    @Test
    void detectaCredencialesInvalidasYBaseInexistenteParaElDiagnostico() {
        ConfiguracionBd config = new ConfiguracionBd("localhost", "5432", "inexistente", "admin", "clave");
        SQLException claveMala = new SQLException("password authentication failed", "28P01");
        SQLException sinBase = new SQLException("database \"inexistente\" does not exist", "3D000");

        assertTrue(ErrorBaseDatos.esErrorDeConexionODestino(claveMala));
        assertTrue(ErrorBaseDatos.describirFalloDeConexion(claveMala, config).contains("DB_USER y DB_PASS"));
        assertTrue(ErrorBaseDatos.esErrorDeConexionODestino(sinBase));
        assertTrue(ErrorBaseDatos.describirFalloDeConexion(sinBase, config).contains("DB_DATABASE no existe"));
    }

    private ErrorBaseDatos.Tipo clasificar(String estadoSql) {
        return ErrorBaseDatos.clasificar(new RuntimeException(new SQLException("detalle técnico", estadoSql)));
    }
}
