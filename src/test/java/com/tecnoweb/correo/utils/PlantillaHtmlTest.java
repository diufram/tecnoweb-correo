package com.tecnoweb.correo.utils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.comandos.Respuesta;
import org.junit.jupiter.api.Test;

class PlantillaHtmlTest {
    private final PlantillaHtml plantilla = new PlantillaHtml();

    @Test
    void dibujaElTituloYLasFilasDeLaRespuesta() {
        Respuesta respuesta = new Respuesta("Usuarios", new String[][] {{"Nombre", "Correo"}, {"Ana", "ana@correo.com"}});

        String html = plantilla.renderizarRespuesta(respuesta);

        assertTrue(html.contains("Usuarios"));
        assertTrue(html.contains("Ana"));
        assertTrue(html.contains("ana@correo.com"));
    }

    @Test
    void escapaElContenidoParaQueNoSeInterpreteComoHtml() {
        Respuesta respuesta = new Respuesta("<script>alert(1)</script>", new String[][] {{"Dato"}, {"<b>x</b>"}});

        String html = plantilla.renderizarRespuesta(respuesta);

        assertFalse(html.contains("<script>"));
        assertTrue(html.contains("&lt;script&gt;"));
        assertTrue(html.contains("&lt;b&gt;x&lt;/b&gt;"));
    }

    @Test
    void indicaCuandoLaOperacionNoDevuelveFilas() {
        String html = plantilla.renderizarRespuesta(new Respuesta("Listo", null));

        assertTrue(html.contains("sin resultados"));
    }

    @Test
    void dibujaUnErrorEscapado() {
        String html = plantilla.renderizarError("Falla <grave>");

        assertTrue(html.contains("Falla &lt;grave&gt;"));
    }
}
