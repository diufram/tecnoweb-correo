package com.tecnoweb.correo.core.validacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidadorTest {
    private final Validador v = new Validador();

    @Test
    void devuelveLosValoresConvertidosCuandoTodoEsValido() {
        assertEquals("Ana", v.campo("nombre", "Ana").texto().requerido().soloLetras().valor());
        assertEquals(7L, v.campo("rol_id", 7L).numero().requerido().minimo(1).valor());
        assertEquals("ana@correo.com", v.campo("correo", "ana@correo.com").correo().requerido().valor());
        assertEquals(true, v.campo("activo", true).booleano().valor());
        assertEquals(LocalDate.of(2026, 3, 1), v.campo("desde", LocalDate.of(2026, 3, 1)).fecha().valor());
        assertDoesNotThrow(v::verificar);
    }

    @Test
    void unCampoOpcionalAusenteNoFallaNiAplicaLasDemasReglas() {
        assertNull(v.campo("apellido", null).texto().minCaracteres(2).maxCaracteres(50).soloLetras().valor());
        assertNull(v.campo("tecnico_id", null).numero().minimo(1).valor());
        assertNull(v.campo("desde", null).fecha().valor());
        assertDoesNotThrow(v::verificar);
    }

    @Test
    void unCampoRequeridoAusenteSeInformaSinImportarElOrdenDeLaCadena() {
        v.campo("nombre", null).texto().minCaracteres(3).requerido().valor();
        v.campo("rol_id", null).numero().minimo(1).requerido().valor();

        assertEquals(Map.of("nombre", "es obligatorio", "rol_id", "es obligatorio"), errores());
    }

    @Test
    void informaSoloElPrimerErrorDeCadaCampo() {
        v.campo("nombre", "A1").texto().minCaracteres(3).maxCaracteres(10).soloLetras().valor();

        assertEquals(Map.of("nombre", "debe tener entre 3 y 10 caracteres"), errores());
    }

    @Test
    void elMensajeDeLongitudDependeDeLosLimitesIndicados() {
        v.campo("solo_minimo", "ab").texto().minCaracteres(3).valor();
        v.campo("solo_maximo", "abcdef").texto().maxCaracteres(5).valor();

        assertEquals(Map.of(
                "solo_minimo", "debe tener al menos 3 caracteres",
                "solo_maximo", "debe tener como máximo 5 caracteres"), errores());
    }

    @Test
    void agrupaLosErroresDeTodosLosCampos() {
        v.campo("nombre", "A1").texto().soloLetras().valor();
        v.campo("rol_id", 0L).numero().minimo(1).valor();
        v.campo("cantidad", 11L).numero().maximo(10).valor();
        v.campo("correo", "no-es-correo").correo().valor();
        v.campo("desde", "01/03/2026").fecha().valor();

        assertEquals(Map.of(
                "nombre", "debe contener solo letras",
                "rol_id", "debe ser mayor o igual que 1",
                "cantidad", "debe ser menor o igual que 10",
                "correo", "debe ser un correo válido",
                "desde", "debe ser una fecha válida con formato yyyy-MM-dd"), errores());
    }

    @Test
    void rechazaUnTipoIncorrecto() {
        v.campo("nombre", 5L).texto().valor();
        v.campo("rol_id", "dos").numero().valor();
        v.campo("activo", "si").booleano().valor();
        v.campo("desde", 20260301L).fecha().valor();

        assertEquals(Map.of(
                "nombre", "debe ser un texto entre comillas",
                "rol_id", "debe ser un número entero",
                "activo", "debe ser true o false",
                "desde", "debe ser una fecha válida con formato yyyy-MM-dd"), errores());
    }

    @Test
    void unValorInvalidoDevuelveNuloYNoElDatoRechazado() {
        assertNull(v.campo("nombre", "A1").texto().soloLetras().valor());
        assertNull(v.campo("rol_id", 0L).numero().minimo(1).valor());
    }

    @Test
    void unaFechaEscritaComoTextoEntreComillasSeRechaza() {
        v.campo("desde", "2026-03-01").fecha().valor();

        assertEquals(Map.of("desde", "debe ser una fecha válida con formato yyyy-MM-dd"), errores());
    }

    @Test
    void soloNumerosYPatronPropioValidanElTexto() {
        v.campo("codigo", "12a").texto().soloNumeros().valor();
        v.campo("placa", "abc").texto().patron("^\\d{3}[A-Z]{3}$", "debe tener el formato 123ABC").valor();

        assertEquals(Map.of(
                "codigo", "debe contener solo números",
                "placa", "debe tener el formato 123ABC"), errores());
    }

    @Test
    void campoSinValorExplicitoLoTomaDelOrigenPorSuNombre() {
        Validador desdeOrigen = new Validador(Map.of("ci", "1234567", "edad", 20L)::get);

        assertEquals("1234567", desdeOrigen.campo("ci").texto().requerido().valor());
        assertEquals(20L, desdeOrigen.campo("edad").numero().valor());
        assertNull(desdeOrigen.campo("apellido").texto().valor());
        assertDoesNotThrow(desdeOrigen::verificar);
    }

    @Test
    void elMismoNombreDeCampoConservaSoloSuPrimerError() {
        v.campo("ci", "1").texto().minCaracteres(5).valor();
        v.campo("ci", null).texto().requerido().valor();

        assertEquals(Map.of("ci", "debe tener al menos 5 caracteres"), errores());
    }

    private Map<String, String> errores() {
        return assertThrows(ErrorValidacion.class, v::verificar).getErroresPorCampo();
    }
}
