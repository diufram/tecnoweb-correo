package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.Test;

class AnalizadorLexicoTest {
    @Test
    void comandoSinValoresConEspaciosYPuntoYComa() {
        ComandoLeido dto = AnalizadorLexico.leer("  ayuda  [   ] ; ");

        assertEquals("AYUDA", dto.nombre());
        assertTrue(dto.valores().isEmpty());
    }

    @Test
    void asteriscoEquivaleAUnComandoSinValores() {
        ComandoLeido dto = AnalizadorLexico.leer(" listar_usuario [ * ] ");

        assertEquals("LISTAR_USUARIO", dto.nombre());
        assertTrue(dto.valores().isEmpty());
    }

    @Test
    void leeTextoEnteroYBooleanoEnElOrdenEscrito() {
        ComandoLeido dto = AnalizadorLexico.leer("REGISTRAR_X[ \"Ana\" , 20, -3, true, FALSE ]");

        assertEquals(5, dto.valores().size());
        assertEquals("Ana", dto.valores().get(0));
        assertEquals(20L, dto.valores().get(1));
        assertEquals(-3L, dto.valores().get(2));
        assertEquals(true, dto.valores().get(3));
        assertEquals(false, dto.valores().get(4));
    }

    @Test
    void leeTextoConUtf8ComillasEscapadasYBarra() {
        ComandoLeido dto = AnalizadorLexico.leer(
                "REGISTRAR_X[\"Acceso y Autenticación\", \"Error \\\"grave\\\", ruta C:\\\\soporte\"]");

        assertEquals("Acceso y Autenticación", dto.valores().get(0));
        assertEquals("Error \"grave\", ruta C:\\soporte", dto.valores().get(1));
    }

    @Test
    void lasComasDentroDeUnTextoNoSeparanValores() {
        ComandoLeido dto = AnalizadorLexico.leer("REGISTRAR_X[\"a, b\", 1]");

        assertEquals(2, dto.valores().size());
        assertEquals("a, b", dto.valores().get(0));
    }

    @Test
    void valoresVaciosQuedanComoNulos() {
        ComandoLeido dto = AnalizadorLexico.leer("ACTUALIZAR_USUARIO[2, , \"Paz\", ]");

        assertEquals(4, dto.valores().size());
        assertNull(dto.valores().get(1));
        assertEquals("Paz", dto.valores().get(2));
        assertNull(dto.valores().get(3));
    }

    @Test
    void rechazaSintaxisIncorrecta() {
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer(""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("hola necesito ayuda"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X \"a\""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[\"a\""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[\"a]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[\"a\" \"b\"]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[sinComillas]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[1.5]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[nombre=\"Ana\"]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[*, 1]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leer("REGISTRAR_X[1] sobra"));
    }
}
