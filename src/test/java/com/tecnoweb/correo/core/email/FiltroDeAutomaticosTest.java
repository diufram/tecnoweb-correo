package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class FiltroDeAutomaticosTest {
    private final FiltroDeAutomaticos filtro = new FiltroDeAutomaticos("Mesa@Tecnoweb.org.bo");

    @Test
    void dejaPasarUnCorreoNormalDeUnaPersona() {
        assertFalse(filtro.motivoParaDescartar(correo("ana@correo.com", Map.of())).isPresent());
    }

    @Test
    void dejaPasarAutoSubmittedNo() {
        assertFalse(filtro.motivoParaDescartar(correo("ana@correo.com", Map.of("Auto-Submitted", "no"))).isPresent());
    }

    @Test
    void descartaLoQueEnvioElPropioSistemaSinImportarMayusculas() {
        assertTrue(filtro.motivoParaDescartar(correo("mesa@tecnoweb.org.bo", Map.of())).isPresent());
    }

    @Test
    void descartaLosRebotesDelServidor() {
        assertTrue(filtro.motivoParaDescartar(correo("MAILER-DAEMON@mail.com", Map.of())).isPresent());
        assertTrue(filtro.motivoParaDescartar(correo("postmaster@mail.com", Map.of())).isPresent());
        assertTrue(filtro.motivoParaDescartar(correo("ana@correo.com", Map.of("Return-Path", "<>"))).isPresent());
    }

    @Test
    void descartaLasRespuestasAutomaticas() {
        assertTrue(filtro.motivoParaDescartar(correo("ana@correo.com", Map.of("Auto-Submitted", "auto-replied")))
                .isPresent());
        assertTrue(filtro.motivoParaDescartar(correo("ana@correo.com", Map.of("X-Autoreply", "yes"))).isPresent());
    }

    @Test
    void descartaLosCorreosMasivosYDeListas() {
        assertTrue(filtro.motivoParaDescartar(correo("ofertas@tienda.com", Map.of("Precedence", "Bulk"))).isPresent());
        assertTrue(filtro.motivoParaDescartar(correo("ofertas@tienda.com", Map.of("List-Unsubscribe", "<mailto:x>")))
                .isPresent());
    }

    private CorreoRecibido correo(String remitente, Map<String, String> cabeceras) {
        return new CorreoRecibido("<id@x>", remitente, "HELP[]", "", cabeceras);
    }
}
