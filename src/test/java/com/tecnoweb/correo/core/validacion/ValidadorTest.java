package com.tecnoweb.correo.core.validacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;


import com.tecnoweb.correo.core.validacion.reglas.FormatoCorreo;
import com.tecnoweb.correo.core.validacion.reglas.Longitud;
import com.tecnoweb.correo.core.validacion.reglas.Minimo;
import com.tecnoweb.correo.core.validacion.reglas.Obligatorio;
import com.tecnoweb.correo.core.validacion.reglas.SoloLetras;
import com.tecnoweb.correo.core.validacion.reglas.SoloNumeros;
import com.tecnoweb.correo.core.validacion.reglas.Todas;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidadorTest {
    private final Validador validador = new Validador();

    @Test
    void devuelveLosValoresConvertidosCuandoTodoEsValido() {
        assertEquals("Ana", validador.texto("nombre", "Ana", new Obligatorio<>(), new SoloLetras()));
        assertEquals(7L, validador.numero("rol_id", 7L, new Obligatorio<>(), new Minimo(1)));
        assertEquals("ana@correo.com", validador.correo("correo", "ana@correo.com", new Obligatorio<>()));
        assertEquals(true, validador.booleano("activo", true));
        assertEquals(LocalDate.of(2026, 3, 1), validador.fecha("desde", "2026-03-01"));
        assertDoesNotThrow(validador::verificar);
    }

    @Test
    void unCampoOpcionalAusenteNoFallaNiAplicaLasDemasReglas() {
        assertNull(validador.texto("apellido", null, new Longitud(2, 50), new SoloLetras()));
        assertNull(validador.numero("tecnico_id", null, new Minimo(1)));
        assertDoesNotThrow(validador::verificar);
    }

    @Test
    void unCampoObligatorioAusenteSeInforma() {
        validador.texto("nombre", null, new Obligatorio<>());

        assertEquals(Map.of("nombre", "es obligatorio"), errores());
    }

    @Test
    void informaSoloElPrimerErrorDeCadaCampo() {
        validador.texto("nombre", "A1", new Longitud(3, 10), new SoloLetras());

        assertEquals(Map.of("nombre", "debe tener entre 3 y 10 caracteres"), errores());
    }

    @Test
    void agrupaLosErroresDeTodosLosCampos() {
        validador.texto("nombre", "A1", new SoloLetras());
        validador.numero("rol_id", 0L, new Minimo(1));
        validador.correo("correo", "no-es-correo");
        validador.fecha("desde", "01/03/2026");

        assertEquals(Map.of(
                "nombre", "debe contener solo letras",
                "rol_id", "debe ser mayor o igual que 1",
                "correo", "debe ser un correo válido",
                "desde", "debe ser una fecha válida con formato yyyy-MM-dd"), errores());
    }

    @Test
    void rechazaUnTipoIncorrecto() {
        validador.texto("nombre", 5L);
        validador.numero("rol_id", "dos");
        validador.booleano("activo", "si");
        validador.fecha("desde", 20260301L);

        assertEquals(Map.of(
                "nombre", "debe ser un texto entre comillas",
                "rol_id", "debe ser un número entero",
                "activo", "debe ser true o false",
                "desde", "debe ser una fecha válida con formato yyyy-MM-dd"), errores());
    }

    @Test
    void rechazaUnaFechaQueNoExisteEnElCalendario() {
        validador.fecha("desde", "2026-02-30");

        assertEquals(1, errores().size());
    }

    @Test
    void unaReglaPuedeUsarseSolaOAgruparseConOtrasEnUnMismoCampo() {
        Regla<String> nombrePersona = new Todas<>(new Longitud(2, 10), new SoloLetras());

        validador.texto("nombre", "Ana", nombrePersona);
        validador.texto("apellido", "P3rez", nombrePersona);
        validador.texto("codigo", "12a", new SoloNumeros());
        validador.texto("correo_alterno", "x", new FormatoCorreo());

        assertEquals(Map.of(
                "apellido", "debe contener solo letras",
                "codigo", "debe contener solo números",
                "correo_alterno", "debe ser un correo válido"), errores());
    }

    @Test
    void permiteReglasPropiasConElMismoContrato() {
        Regla<String> empiezaConMayuscula = valor -> Character.isUpperCase(valor.charAt(0))
                ? java.util.Optional.empty()
                : java.util.Optional.of("debe empezar con mayúscula");

        validador.texto("nombre", "ana", empiezaConMayuscula);

        assertEquals(Map.of("nombre", "debe empezar con mayúscula"), errores());
    }

    private Map<String, String> errores() {
        return assertThrows(ErrorValidacion.class, validador::verificar).getErroresPorCampo();
    }
}
