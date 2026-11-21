package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AnalizadorLexicoTest {

    private static final String REMITENTE = "ana@correo.com";

    private static CorreoEntrante correo(String asunto) {
        return new CorreoEntrante(REMITENTE, "Ana", asunto, "<id@correo.com>", List.of(), "", List.of());
    }

    private static ComandosServicio servicioQueSaluda() {
        return new ComandosServicio() {
            @Override
            public List<Comando> comandos() {
                return List.of(Comando.de("SALUDAR").acceso(Acceso.PUBLICO)
                        .ejecuta(s -> new RespuestaDTO("Saludo", new String[][] {{"Hola"}}, null)));
            }

            @Override
            protected Optional<String> rolActivoDe(String correo) {
                return Optional.empty();
            }
        };
    }

    @Test
    void sintaxisIncorrectaDevuelveUnErrorSinLlamarAlServicio() {
        AnalizadorLexico analizador = new AnalizadorLexico(List.of(servicioQueSaluda()));

        RespuestaDTO respuesta = analizador.analizar(correo("hola, necesito ayuda"));

        assertTrue(respuesta.getError().startsWith("Sintaxis incorrecta:"));
    }

    @Test
    void comandoQueNingunServicioAtiendeDevuelveUnError() {
        AnalizadorLexico analizador = new AnalizadorLexico(List.of(servicioQueSaluda()));

        RespuestaDTO respuesta = analizador.analizar(correo("INVENTAR[*]"));

        assertEquals("El comando 'INVENTAR' no existe. Usa AYUDA[*] para ver los comandos disponibles.",
                respuesta.getError());
    }

    @Test
    void comandoValidoSeEntregaAlServicioQueLoAtiende() {
        AnalizadorLexico analizador = new AnalizadorLexico(List.of(servicioQueSaluda()));

        RespuestaDTO respuesta = analizador.analizar(correo("SALUDAR[*]"));

        assertNull(respuesta.getError());
    }
}
