package com.tecnoweb.correo.shared.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ParamType;
import java.util.List;
import org.junit.jupiter.api.Test;

class LexerTest {

    @Test
    void parsesEmptyCommandWithWhitespaceAndSemicolon() {
        CommandDTO dto = Lexer.parse("  help  [   ] ; ");
        assertEquals("HELP", dto.getCommand());
        assertEquals(0, dto.getParameterCount());
    }

    @Test
    void parsesStringsIntegersBooleansInAnyOrder() {
        CommandDTO dto = Lexer.parse(
                "INSERT_PRIORIDAD[ horas = 20 , codigo=\"LOW\", nombre = \"Baja\", peso=1 ]"
        );

        assertEquals("INSERT_PRIORIDAD", dto.getCommand());
        assertEquals(ParamType.STRING, dto.getParam("nombre").getType());
        assertEquals("Baja", dto.getParam("nombre").getRawValue());
        assertEquals(ParamType.STRING, dto.getParam("codigo").getType());
        assertEquals("LOW", dto.getParam("codigo").getRawValue());
        assertEquals(ParamType.INTEGER, dto.getParam("peso").getType());
        assertEquals("1", dto.getParam("peso").getRawValue());
        assertEquals(ParamType.INTEGER, dto.getParam("horas").getType());
        assertEquals("20", dto.getParam("horas").getRawValue());
    }

    @Test
    void parsesUtf8EscapedQuotesAndBooleanLiteral() {
        CommandDTO dto = Lexer.parse(
                "UPDATE_CATEGORIA[id=1, activo=false, nombre=\"Acceso y Autenticación\", descripcion=\"Error \\\"Moodle\\\", ruta C:\\\\soporte\"]"
        );

        assertEquals(ParamType.INTEGER, dto.getParam("id").getType());
        assertEquals("1", dto.getParam("id").getRawValue());
        assertEquals(ParamType.BOOLEAN, dto.getParam("activo").getType());
        assertEquals("false", dto.getParam("activo").getRawValue());
        assertEquals("Acceso y Autenticación", dto.getParam("nombre").getRawValue());
        assertEquals("Error \"Moodle\", ruta C:\\soporte", dto.getParam("descripcion").getRawValue());
    }

    @Test
    void parsesIntegerStringAndEmptyArrays() {
        CommandDTO dto = Lexer.parse(
                "INSERT_USUARIO[nombre=\"Juan\", sesion=false, prioridad=[1, 2, 3, 4], tags=[\"Red\", \"VPN, WiFi\"], vacio=[]]"
        );

        assertEquals(ParamType.BOOLEAN, dto.getParam("sesion").getType());
        assertEquals("false", dto.getParam("sesion").getRawValue());

        assertEquals(ParamType.INT_ARRAY, dto.getParam("prioridad").getType());
        assertEquals(List.of("1", "2", "3", "4"), dto.getParam("prioridad").getListValues());

        assertEquals(ParamType.STRING_ARRAY, dto.getParam("tags").getType());
        assertEquals(List.of("Red", "VPN, WiFi"), dto.getParam("tags").getListValues());

        assertEquals(ParamType.EMPTY_ARRAY, dto.getParam("vacio").getType());
        assertTrue(dto.getParam("vacio").getListValues().isEmpty());
    }

    @Test
    void rejectsMixedArraysDecimalsUnquotedStringsAndDuplicateKeys() {
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_USUARIO[prioridad=[1, \"dos\"]]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_PRIORIDAD[peso=1.5]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_CATEGORIA[nombre=Redes]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_CATEGORIA[nombre=\"A\", nombre=\"B\"]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_CATEGORIA[\"Redes\", descripcion=\"x\"]"));
    }

    @Test
    void emptyValuesAreLeftOutAsNotSent() {
        CommandDTO command = Lexer.parse("INSERT_CATEGORIA[nombre=\"Redes\", descripcion=, activo=\"\", otro=\"   \"]");

        assertEquals(1, command.getParameterCount());
        assertTrue(command.hasParam("nombre"));
        assertFalse(command.hasParam("descripcion"));
        assertFalse(command.hasParam("activo"));
        assertFalse(command.hasParam("otro"));
    }

    @Test
    void emptyValueBeforeClosingBracketIsAccepted() {
        CommandDTO command = Lexer.parse("LIST_FAQ[todos=]");

        assertEquals(0, command.getParameterCount());
    }

    @Test
    void duplicateKeysStillFailWhenOneValueIsEmpty() {
        assertThrows(LexerException.class, () -> Lexer.parse("SHOW_FAQ[id=, id=1]"));
    }

    @Test
    void blankStringsInsideArraysAreKept() {
        CommandDTO command = Lexer.parse("INSERT_USUARIO[tags=[\"\", \"a\"]]");

        assertEquals(2, command.getParam("tags").getListValues().size());
    }

    @Test
    void parsesPositionalParametersInCommandOrder() {
        CommandDTO dto = Lexer.parse("  insert_prioridad [ \"Baja\" , \"LOW\", 1, 20 ] ");

        assertEquals("INSERT_PRIORIDAD", dto.getCommand());
        assertEquals("Baja", dto.getParam("nombre").getRawValue());
        assertEquals("LOW", dto.getParam("codigo").getRawValue());
        assertEquals(ParamType.INTEGER, dto.getParam("peso").getType());
        assertEquals("20", dto.getParam("horas").getRawValue());
    }

    @Test
    void positionalSyntaxSupportsEscapedQuotesUtf8BooleansAndArrays() {
        CommandDTO faq = Lexer.parse("INSERT_FAQ[\"¿Cómo \\\"reinicio\\\"?\", \"Pulsa el botón\"]");
        assertEquals("¿Cómo \"reinicio\"?", faq.getParam("pregunta").getRawValue());

        CommandDTO bot = Lexer.parse("BOT_PREGUNTAR[true, \"hola\"]");
        assertEquals(ParamType.BOOLEAN, bot.getParam("nueva").getType());

        CommandDTO user = Lexer.parse(
                "INSERT_USUARIO[\"Ana\",\"Paz\",\"a@x.com\",true,\"DOCENTE\",\"\",[1,2]]");
        assertFalse(user.hasParam("moodle_user_id"));
        assertEquals(2, user.getParam("categoria").getListValues().size());
    }

    @Test
    void wildcardMeansNoFilter() {
        CommandDTO dto = Lexer.parse("LIST_USUARIO[\"*\"]");

        assertEquals("LIST_USUARIO", dto.getCommand());
        assertEquals(0, dto.getParameterCount());
        assertEquals(0, Lexer.parse("LIST_USUARIO[*]").getParameterCount());
    }

    @Test
    void rejectsMalformedPositionalSyntax() {
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_FAQ[\"a\", \"b\", \"c\"]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_FAQ[\"a\", \"b]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_FAQ[\"a\", \"b\",]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_FAQ[\"a\" \"b\"]"));
        assertThrows(LexerException.class, () -> Lexer.parse("INSERT_FAQ[sinComillas]"));
    }
}
