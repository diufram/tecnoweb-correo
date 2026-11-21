package com.tecnoweb.correo.core.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.comandos.ErrorComando;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class ComandoDTOTest {
    private static ComandoDTO comando(String asunto) {
        return AnalizadorLexico.leerComando(asunto);
    }

    private static String mensajeDeError(String asunto, Consumer<ComandoDTO> accion) {
        return assertThrows(ErrorComando.class, () -> accion.accept(comando(asunto))).getMessage();
    }

    @Test
    void campoObligatorioAusenteDevuelveSuMensaje() {
        assertEquals("El campo 'nombre' es obligatorio.", mensajeDeError("REGISTRAR[*]", c -> c.campo(0, "nombre").texto()));
    }

    @Test
    void valorVacioEnUnCampoObligatorioEsRechazado() {
        assertEquals("El campo 'texto' es obligatorio.", mensajeDeError("PREGUNTAR[1, ]", c -> c.campo(1, "texto").texto()));
    }

    @Test
    void textoSinComillasEsRechazado() {
        assertEquals("El campo 'nombre' debe ser un texto entre comillas.",
                mensajeDeError("REGISTRAR[12]", c -> c.campo(0, "nombre").texto()));
    }

    @Test
    void enteroConComillasEsRechazadoYSinComillasEsAceptado() {
        assertEquals("El campo 'id' debe ser un número entero.",
                mensajeDeError("MOSTRAR[\"1232\"]", c -> c.campo(0, "id").entero()));
        assertEquals(1232L, comando("MOSTRAR[1232]").campo(0, "id").entero());
    }

    @Test
    void enteroFueraDeRangoEsRechazado() {
        assertEquals("El campo 'id' debe ser un número entero.",
                mensajeDeError("MOSTRAR[99999999999999999999]", c -> c.campo(0, "id").entero()));
    }

    @Test
    void booleanoConComillasEsRechazadoYSinComillasEsAceptado() {
        assertEquals("El campo 'activo' debe ser true o false.",
                mensajeDeError("LISTAR[\"true\"]", c -> c.campo(0, "activo").opcional().booleano()));
        assertTrue(comando("LISTAR[true]").campo(0, "activo").booleano());
    }

    @Test
    void correoDebeTenerFormatoValido() {
        assertEquals("El campo 'correo' debe ser un correo válido.",
                mensajeDeError("REGISTRAR[\"ana@\"]", c -> c.campo(0, "correo").correo()));
        assertEquals("ana@correo.com", comando("REGISTRAR[\"ana@correo.com\"]").campo(0, "correo").correo());
    }

    @Test
    void opcionalAusenteOVacioDevuelveVacio() {
        ComandoDTO comando = comando("ACTUALIZAR[2, , \"Paz\"]");

        assertTrue(comando.campo(1, "nombre").opcional().texto().isEmpty());
        assertEquals("Paz", comando.campo(2, "apellido").opcional().texto().orElseThrow());
        assertTrue(comando.campo(3, "correo").opcional().texto().isEmpty());
    }

    @Test
    void masValoresQueLosEsperadosEsRechazado() {
        assertEquals("Se esperaban como máximo 1 valores y llegaron 2.",
                mensajeDeError("MOSTRAR[1, \"x\"]", c -> c.verificarCantidad(1)));
    }
}
