package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.TipoParametro;
import java.util.List;
import org.junit.jupiter.api.Test;

class AnalizadorLexicoSintaxisTest {

    @Test
    void parsesEmptyCommandWithWhitespaceAndSemicolon() {
        ComandoDTO dto = AnalizadorLexico.leerComando("  help  [   ] ; ");
        assertEquals("HELP", dto.getComando());
        assertEquals(0, dto.getCantidadParametros());
    }

    @Test
    void parsesStringsIntegersBooleansInAnyOrder() {
        ComandoDTO dto = AnalizadorLexico.leerComando(
                "INSERT_PRIORIDAD[ horas = 20 , codigo=\"LOW\", nombre = \"Baja\", peso=1 ]"
        );

        assertEquals("INSERT_PRIORIDAD", dto.getComando());
        assertEquals(TipoParametro.TEXTO, dto.getParametro("nombre").getTipo());
        assertEquals("Baja", dto.getParametro("nombre").getValorCrudo());
        assertEquals(TipoParametro.TEXTO, dto.getParametro("codigo").getTipo());
        assertEquals("LOW", dto.getParametro("codigo").getValorCrudo());
        assertEquals(TipoParametro.ENTERO, dto.getParametro("peso").getTipo());
        assertEquals("1", dto.getParametro("peso").getValorCrudo());
        assertEquals(TipoParametro.ENTERO, dto.getParametro("horas").getTipo());
        assertEquals("20", dto.getParametro("horas").getValorCrudo());
    }

    @Test
    void parsesUtf8EscapedQuotesAndBooleanLiteral() {
        ComandoDTO dto = AnalizadorLexico.leerComando(
                "UPDATE_CATEGORIA[id=1, activo=false, nombre=\"Acceso y Autenticación\", descripcion=\"Error \\\"Moodle\\\", ruta C:\\\\soporte\"]"
        );

        assertEquals(TipoParametro.ENTERO, dto.getParametro("id").getTipo());
        assertEquals("1", dto.getParametro("id").getValorCrudo());
        assertEquals(TipoParametro.BOOLEANO, dto.getParametro("activo").getTipo());
        assertEquals("false", dto.getParametro("activo").getValorCrudo());
        assertEquals("Acceso y Autenticación", dto.getParametro("nombre").getValorCrudo());
        assertEquals("Error \"Moodle\", ruta C:\\soporte", dto.getParametro("descripcion").getValorCrudo());
    }

    @Test
    void parsesIntegerStringAndEmptyArrays() {
        ComandoDTO dto = AnalizadorLexico.leerComando(
                "INSERT_USUARIO[nombre=\"Juan\", sesion=false, prioridad=[1, 2, 3, 4], tags=[\"Red\", \"VPN, WiFi\"], vacio=[]]"
        );

        assertEquals(TipoParametro.BOOLEANO, dto.getParametro("sesion").getTipo());
        assertEquals("false", dto.getParametro("sesion").getValorCrudo());

        assertEquals(TipoParametro.LISTA_ENTEROS, dto.getParametro("prioridad").getTipo());
        assertEquals(List.of("1", "2", "3", "4"), dto.getParametro("prioridad").getValoresLista());

        assertEquals(TipoParametro.LISTA_TEXTOS, dto.getParametro("tags").getTipo());
        assertEquals(List.of("Red", "VPN, WiFi"), dto.getParametro("tags").getValoresLista());

        assertEquals(TipoParametro.LISTA_VACIA, dto.getParametro("vacio").getTipo());
        assertTrue(dto.getParametro("vacio").getValoresLista().isEmpty());
    }

    @Test
    void rejectsMixedArraysDecimalsUnquotedStringsAndDuplicateKeys() {
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_USUARIO[prioridad=[1, \"dos\"]]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_PRIORIDAD[peso=1.5]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_CATEGORIA[nombre=Redes]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_CATEGORIA[nombre=\"A\", nombre=\"B\"]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_CATEGORIA[\"Redes\", descripcion=\"x\"]"));
    }

    @Test
    void emptyValuesAreLeftOutAsNotSent() {
        ComandoDTO command = AnalizadorLexico.leerComando("INSERT_CATEGORIA[nombre=\"Redes\", descripcion=, activo=\"\", otro=\"   \"]");

        assertEquals(1, command.getCantidadParametros());
        assertTrue(command.tieneParametro("nombre"));
        assertFalse(command.tieneParametro("descripcion"));
        assertFalse(command.tieneParametro("activo"));
        assertFalse(command.tieneParametro("otro"));
    }

    @Test
    void emptyValueBeforeClosingBracketIsAccepted() {
        ComandoDTO command = AnalizadorLexico.leerComando("LIST_FAQ[todos=]");

        assertEquals(0, command.getCantidadParametros());
    }

    @Test
    void duplicateKeysStillFailWhenOneValueIsEmpty() {
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("SHOW_FAQ[id=, id=1]"));
    }

    @Test
    void blankStringsInsideArraysAreKept() {
        ComandoDTO command = AnalizadorLexico.leerComando("INSERT_USUARIO[tags=[\"\", \"a\"]]");

        assertEquals(2, command.getParametro("tags").getValoresLista().size());
    }

    @Test
    void parsesPositionalParametersInCommandOrder() {
        ComandoDTO dto = AnalizadorLexico.leerComando("  insert_prioridad [ \"Baja\" , \"LOW\", 1, 20 ] ");

        assertEquals("INSERT_PRIORIDAD", dto.getComando());
        assertEquals("Baja", dto.getParametro("nombre").getValorCrudo());
        assertEquals("LOW", dto.getParametro("codigo").getValorCrudo());
        assertEquals(TipoParametro.ENTERO, dto.getParametro("peso").getTipo());
        assertEquals("20", dto.getParametro("horas").getValorCrudo());
    }

    @Test
    void positionalSyntaxSupportsEscapedQuotesUtf8BooleansAndArrays() {
        ComandoDTO faq = AnalizadorLexico.leerComando("INSERT_FAQ[\"¿Cómo \\\"reinicio\\\"?\", \"Pulsa el botón\"]");
        assertEquals("¿Cómo \"reinicio\"?", faq.getParametro("pregunta").getValorCrudo());

        ComandoDTO bot = AnalizadorLexico.leerComando("BOT_PREGUNTAR[true, \"hola\"]");
        assertEquals(TipoParametro.BOOLEANO, bot.getParametro("nueva").getTipo());

        ComandoDTO user = AnalizadorLexico.leerComando(
                "INSERT_USUARIO[\"Ana\",\"Paz\",\"a@x.com\",true,\"DOCENTE\",\"\",[1,2]]");
        assertFalse(user.tieneParametro("moodle_user_id"));
        assertEquals(2, user.getParametro("categoria").getValoresLista().size());
    }

    @Test
    void wildcardMeansNoFilter() {
        ComandoDTO dto = AnalizadorLexico.leerComando("LIST_USUARIO[\"*\"]");

        assertEquals("LIST_USUARIO", dto.getComando());
        assertEquals(0, dto.getCantidadParametros());
        assertEquals(0, AnalizadorLexico.leerComando("LIST_USUARIO[*]").getCantidadParametros());
    }

    @Test
    void rejectsMalformedPositionalSyntax() {
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_FAQ[\"a\", \"b\", \"c\"]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_FAQ[\"a\", \"b]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_FAQ[\"a\", \"b\",]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_FAQ[\"a\" \"b\"]"));
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("INSERT_FAQ[sinComillas]"));
    }

    @Test
    void asteriscoEquivaleAUnComandoSinParametros() {
        ComandoDTO dto = AnalizadorLexico.leerComando(" listar_usuario [ * ] ");

        assertEquals("LISTAR_USUARIO", dto.getComando());
        assertEquals(0, dto.getCantidadParametros());
    }

    @Test
    void asteriscoNoSePuedeCombinarConParametros() {
        assertThrows(ErrorLexico.class, () -> AnalizadorLexico.leerComando("LISTAR_USUARIO[*, rol=\"DOCENTE\"]"));
    }
}
