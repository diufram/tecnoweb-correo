package com.tecnoweb.correo.core.validacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import java.util.List;
import org.junit.jupiter.api.Test;

class MotorValidacionTest {

    private final MotorValidacion motor = new MotorValidacion();

    private String mensajeDeError(List<Campo> campos, String comando) {
        return assertThrows(ErrorValidacion.class, () -> motor.validar(campos, AnalizadorLexico.leerComando(comando))).getMessage();
    }

    @Test
    void campoObligatorioAusenteDevuelveSuMensaje() {
        List<Campo> campos = List.of(new Campo("nombre", TipoCampo.TEXTO, true));

        assertEquals("El campo 'nombre' es obligatorio.", mensajeDeError(campos, "REGISTRAR[*]"));
    }

    @Test
    void textoVacioCuentaComoAusente() {
        List<Campo> campos = List.of(new Campo("texto", TipoCampo.TEXTO, true));

        assertEquals("El campo 'texto' es obligatorio.", mensajeDeError(campos, "PREGUNTAR[texto=\"\"]"));
    }

    @Test
    void textoSinComillasEsRechazado() {
        List<Campo> campos = List.of(new Campo("nombre", TipoCampo.TEXTO, true));

        assertEquals("El campo 'nombre' debe ser un texto entre comillas.",
                mensajeDeError(campos, "REGISTRAR[nombre=12]"));
    }

    @Test
    void enteroConComillasEsRechazadoYSinComillasEsAceptado() {
        List<Campo> campos = List.of(new Campo("id", TipoCampo.ENTERO, true));

        assertEquals("El campo 'id' debe ser un número entero.", mensajeDeError(campos, "MOSTRAR[id=\"1232\"]"));
        assertEquals(1232L, motor.validar(campos, AnalizadorLexico.leerComando("MOSTRAR[id=1232]")).entero("id"));
    }

    @Test
    void booleanoConComillasEsRechazado() {
        List<Campo> campos = List.of(new Campo("activo", TipoCampo.BOOLEANO, false));

        assertEquals("El campo 'activo' debe ser true o false.", mensajeDeError(campos, "LISTAR[activo=\"true\"]"));
        assertTrue(motor.validar(campos, AnalizadorLexico.leerComando("LISTAR[activo=true]")).booleano("activo"));
    }

    @Test
    void fechaDebeTenerFormatoYExistirEnElCalendario() {
        List<Campo> campos = List.of(new Campo("desde", TipoCampo.FECHA, false));
        String esperado = "El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd.";

        assertEquals(esperado, mensajeDeError(campos, "CALCULAR[desde=\"20/11/2026\"]"));
        assertEquals(esperado, mensajeDeError(campos, "CALCULAR[desde=\"2026-02-30\"]"));
        assertEquals("2026-11-20", motor.validar(campos, AnalizadorLexico.leerComando("CALCULAR[desde=\"2026-11-20\"]")).texto("desde"));
    }

    @Test
    void fechaHoraExigeElFormatoCompleto() {
        List<Campo> campos = List.of(new Campo("momento", TipoCampo.FECHA_HORA, false));
        String esperado = "El campo 'momento' debe ser una fecha y hora válidas con formato yyyy-MM-ddTHH:mm:ss.";

        assertEquals(esperado, mensajeDeError(campos, "CALCULAR[momento=\"2026-11-20 14:30\"]"));
        assertEquals(esperado, mensajeDeError(campos, "CALCULAR[momento=\"2026-11-20T14:30\"]"));
        assertEquals("2026-11-20T14:30:00",
                motor.validar(campos, AnalizadorLexico.leerComando("CALCULAR[momento=\"2026-11-20T14:30:00\"]")).texto("momento"));
    }

    @Test
    void correoDebeTenerFormatoValido() {
        List<Campo> campos = List.of(new Campo("correo", TipoCampo.CORREO, true));

        assertEquals("El campo 'correo' debe ser un correo válido.", mensajeDeError(campos, "REGISTRAR[correo=\"ana@\"]"));
        assertEquals("ana@correo.com",
                motor.validar(campos, AnalizadorLexico.leerComando("REGISTRAR[correo=\"ana@correo.com\"]")).texto("correo"));
    }

    @Test
    void campoOpcionalAusenteSeOmiteYOpcionalIncorrectoFalla() {
        List<Campo> campos = List.of(new Campo("rol", TipoCampo.TEXTO, false));

        Parametros sinCampo = motor.validar(campos, AnalizadorLexico.leerComando("LISTAR[*]"));
        assertFalse(sinCampo.tiene("rol"));
        assertNull(sinCampo.texto("rol"));
        assertEquals("El campo 'rol' debe ser un texto entre comillas.", mensajeDeError(campos, "LISTAR[rol=5]"));
    }

    @Test
    void camposQueNoEstanEnElEsquemaSeIgnoran() {
        List<Campo> campos = List.of(new Campo("id", TipoCampo.ENTERO, true));

        Parametros parametros = motor.validar(campos, AnalizadorLexico.leerComando("MOSTRAR[id=1, extra=\"x\"]"));

        assertEquals(1, parametros.cantidad());
        assertFalse(parametros.tiene("extra"));
    }

    @Test
    void elPrimerErrorSigueElOrdenDelEsquema() {
        List<Campo> campos = List.of(
                new Campo("nombre", TipoCampo.TEXTO, true),
                new Campo("apellido", TipoCampo.TEXTO, true));

        assertEquals("El campo 'nombre' es obligatorio.", mensajeDeError(campos, "REGISTRAR[*]"));
        assertEquals("El campo 'apellido' es obligatorio.", mensajeDeError(campos, "REGISTRAR[nombre=\"Ana\"]"));
    }
}
