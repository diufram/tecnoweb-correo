package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Test;

class ComandoTest {
    @Test
    void comandoSinValoresConEspaciosYPuntoYComa() {
        Comando dto = Comando.desde("  ayuda  [   ] ; ");

        assertEquals("AYUDA", dto.nombre());
        assertTrue(dto.valores().isEmpty());
    }

    @Test
    void asteriscoEquivaleAUnComandoSinValores() {
        Comando dto = Comando.desde(" listar_usuario [ * ] ");

        assertEquals("LISTAR_USUARIO", dto.nombre());
        assertTrue(dto.valores().isEmpty());
    }

    @Test
    void leeTextoEnteroYBooleanoEnElOrdenEscrito() {
        Comando dto = Comando.desde("REGISTRAR_X[ \"Ana\" , 20, -3, true, FALSE ]");

        assertEquals(5, dto.valores().size());
        assertEquals("Ana", dto.valores().get(0));
        assertEquals(20L, dto.valores().get(1));
        assertEquals(-3L, dto.valores().get(2));
        assertEquals(true, dto.valores().get(3));
        assertEquals(false, dto.valores().get(4));
    }

    @Test
    void leeTextoConUtf8ComillasEscapadasYBarra() {
        Comando dto = Comando.desde(
                "REGISTRAR_X[\"Acceso y Autenticación\", \"Error \\\"grave\\\", ruta C:\\\\soporte\"]");

        assertEquals("Acceso y Autenticación", dto.valores().get(0));
        assertEquals("Error \"grave\", ruta C:\\soporte", dto.valores().get(1));
    }

    @Test
    void lasComasDentroDeUnTextoNoSeparanValores() {
        Comando dto = Comando.desde("REGISTRAR_X[\"a, b\", 1]");

        assertEquals(2, dto.valores().size());
        assertEquals("a, b", dto.valores().get(0));
    }

    @Test
    void valoresVaciosQuedanComoNulos() {
        Comando dto = Comando.desde("ACTUALIZAR_USUARIO[2, , \"Paz\", ]");

        assertEquals(4, dto.valores().size());
        assertNull(dto.valores().get(1));
        assertEquals("Paz", dto.valores().get(2));
        assertNull(dto.valores().get(3));
    }

    @Test
    void rechazaSintaxisIncorrecta() {
        assertThrows(ErrorComando.class, () -> Comando.desde(""));
        assertThrows(ErrorComando.class, () -> Comando.desde("hola necesito ayuda"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X \"a\""));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[\"a\""));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[\"a]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[\"a\" \"b\"]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[sinComillas]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[1.5]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[nombre=\"Ana\"]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[*, 1]"));
        assertThrows(ErrorComando.class, () -> Comando.desde("REGISTRAR_X[1] sobra"));
    }

    @Test
    void tieneFormatoDevuelveSiElAsuntoEsUnComandoSinLanzarExcepcion() {
        assertTrue(Comando.tieneFormato("AYUDA[*]"));
        assertTrue(Comando.tieneFormato("  registrar_solicitante[\"EST\", \"1234567\"]  "));
        assertFalse(Comando.tieneFormato("Oferta de la semana"));
        assertFalse(Comando.tieneFormato("Re: AYUDA[*]"));
        assertFalse(Comando.tieneFormato(""));
        assertFalse(Comando.tieneFormato(null));
    }

    @Test
    void unTextoLibreExplicaLaFormaEsperadaDelAsunto() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> Comando.desde("hola necesito ayuda"));

        assertEquals("El asunto debe tener la forma COMANDO[valor, ...]. Envía AYUDA[*] para ver los comandos "
                + "disponibles.", error.getMessage());
    }

    @Test
    void unAsuntoQueNoEmpiezaConElNombreDelComandoDaUnEjemplo() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> Comando.desde("[*]"));

        assertEquals("El asunto debe empezar con el nombre del comando, por ejemplo AYUDA[*].", error.getMessage());
    }

    @Test
    void unValorSeguidoDeAlgoInesperadoSugiereRevisarComillasYComas() {
        ErrorComando error = assertThrows(ErrorComando.class,
                () -> Comando.desde("REGISTRAR[\"EST,\"1234567\"]"));

        assertTrue(error.getMessage().contains("se esperaba ',' o ']'"));
        assertTrue(error.getMessage().contains("comillas"));
    }

    @Test
    void unNullEscritoAManoExplicaComoOmitirUnCampoOpcional() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> Comando.desde("ACTUALIZAR[\"1\",null]"));

        assertTrue(error.getMessage().contains("Valor no válido 'null'"));
        assertTrue(error.getMessage().contains("déjalo vacío"));
    }
}
