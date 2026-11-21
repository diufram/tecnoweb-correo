package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.TipoParametro;
import org.junit.jupiter.api.Test;

class AnalizadorLexicoSintaxisTest {
    @Test
    void comandoSinValoresConEspaciosYPuntoYComa() {
        ComandoDTO dto = AnalizadorLexico.leerComando("  ayuda  [   ] ; ");

        assertEquals("AYUDA", dto.getComando());
        assertTrue(dto.getValores().isEmpty());
    }

    @Test
    void asteriscoEquivaleAUnComandoSinValores() {
        ComandoDTO dto = AnalizadorLexico.leerComando(" listar_usuario [ * ] ");

        assertEquals("LISTAR_USUARIO", dto.getComando());
        assertTrue(dto.getValores().isEmpty());
    }

    @Test
    void leeTextoEnteroYBooleanoEnElOrdenEscrito() {
        ComandoDTO dto = AnalizadorLexico.leerComando("REGISTRAR_X[ \"Ana\" , 20, -3, true, FALSE ]");

        assertEquals(5, dto.getValores().size());
        assertEquals(TipoParametro.TEXTO, dto.getValores().get(0).getTipo());
        assertEquals("Ana", dto.getValores().get(0).getValorCrudo());
        assertEquals(TipoParametro.ENTERO, dto.getValores().get(1).getTipo());
        assertEquals("-3", dto.getValores().get(2).getValorCrudo());
        assertEquals("true", dto.getValores().get(3).getValorCrudo());
        assertEquals("false", dto.getValores().get(4).getValorCrudo());
    }

    @Test
    void leeTextoConUtf8ComillasEscapadasYBarra() {
        ComandoDTO dto = AnalizadorLexico.leerComando(
                "REGISTRAR_X[\"Acceso y Autenticación\", \"Error \\\"grave\\\", ruta C:\\\\soporte\"]");

        assertEquals("Acceso y Autenticación", dto.getValores().get(0).getValorCrudo());
        assertEquals("Error \"grave\", ruta C:\\soporte", dto.getValores().get(1).getValorCrudo());
    }

    @Test
    void lasComasDentroDeUnTextoNoSeparanValores() {
        ComandoDTO dto = AnalizadorLexico.leerComando("REGISTRAR_X[\"a, b\", 1]");

        assertEquals(2, dto.getValores().size());
        assertEquals("a, b", dto.getValores().get(0).getValorCrudo());
    }

    @Test
    void valoresVaciosSeMarcanComoVacios() {
        ComandoDTO dto = AnalizadorLexico.leerComando("ACTUALIZAR_USUARIO[2, , \"Paz\", ]");

        assertEquals(4, dto.getValores().size());
        assertTrue(dto.getValores().get(1).esVacio());
        assertEquals("Paz", dto.getValores().get(2).getValorCrudo());
        assertTrue(dto.getValores().get(3).esVacio());
    }

    @Test
    void rechazaSintaxisIncorrecta() {
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando(""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("hola necesito ayuda"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X \"a\""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[\"a\""));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[\"a]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[\"a\" \"b\"]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[sinComillas]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[1.5]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[nombre=\"Ana\"]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[*, 1]"));
        assertThrows(ErrorComando.class, () -> AnalizadorLexico.leerComando("REGISTRAR_X[1] sobra"));
    }
}
