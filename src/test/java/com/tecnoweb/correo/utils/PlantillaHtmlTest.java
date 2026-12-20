package com.tecnoweb.correo.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.comandos.Respuesta;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlantillaHtmlTest {
    private final PlantillaHtml plantilla = new PlantillaHtml();

    @Test
    void laTablaDibujaElTituloLosEncabezadosYLasFilas() {
        Respuesta respuesta = new Respuesta.Tabla("Usuarios", List.of("Nombre", "Correo"),
                List.of(List.of("Ana", "ana@correo.com"), List.of("Luis", "luis@correo.com")));

        String html = plantilla.renderizar(respuesta);

        assertTrue(html.contains("Usuarios"));
        assertTrue(html.contains("Correo"));
        assertTrue(html.contains("ana@correo.com"));
        assertTrue(html.contains("luis@correo.com"));
    }

    @Test
    void laTablaSinFilasIndicaQueNoHuboResultados() {
        String html = plantilla.renderizar(new Respuesta.Tabla("Usuarios", List.of("Nombre"), List.of()));

        assertTrue(html.contains("sin resultados"));
    }

    @Test
    void elDetalleDibujaCadaCampoConSuValorYMarcaElEstadoActivo() {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Nombre", "Ana");
        campos.put("Activo", "true");

        String html = plantilla.renderizar(new Respuesta.Detalle("Usuario", campos));

        assertTrue(html.contains("Usuario"));
        assertTrue(html.contains("Nombre"));
        assertTrue(html.contains("Ana"));
        assertTrue(html.contains("border-radius:999px"));
    }

    @Test
    void elMensajeDibujaElTituloYElSubtitulo() {
        String html = plantilla.renderizar(new Respuesta.Mensaje("Listo", "El usuario fue desactivado."));

        assertTrue(html.contains("Listo"));
        assertTrue(html.contains("El usuario fue desactivado."));
    }

    @Test
    void escapaElContenidoDeTodosLosTiposParaQueNoSeInterpreteComoHtml() {
        String tabla = plantilla.renderizar(new Respuesta.Tabla("<script>x</script>", List.of("Dato"),
                List.of(List.of("<b>x</b>"))));
        String mensaje = plantilla.renderizar(new Respuesta.Mensaje("<i>t</i>", "<u>s</u>"));
        String detalle = plantilla.renderizar(new Respuesta.Detalle("Detalle", Map.of("<k>", "<v>")));

        assertFalse(tabla.contains("<script>"));
        assertTrue(tabla.contains("&lt;b&gt;x&lt;/b&gt;"));
        assertTrue(mensaje.contains("&lt;u&gt;s&lt;/u&gt;"));
        assertTrue(detalle.contains("&lt;k&gt;") && detalle.contains("&lt;v&gt;"));
    }

    @Test
    void dibujaUnErrorEscapado() {
        String html = plantilla.renderizarError("Falla <grave>");

        assertTrue(html.contains("Falla &lt;grave&gt;"));
    }

    @Test
    void elAsuntoDeLaRespuestaEsSuTituloYNuncaRepiteElComandoRecibido() {
        Respuesta registro = new Respuesta.Mensaje("Solicitante Registrado", "listo");

        assertEquals("Mesa de ayuda - Solicitante Registrado", plantilla.asuntoDe(registro));
        assertEquals("Mesa de ayuda - Error", plantilla.asuntoDeError());
    }

    @Test
    void losTextosFijosLlevanSusTildes() {
        String error = plantilla.renderizarError("Falla");
        String resultado = plantilla.renderizar(new Respuesta.Mensaje("Titulo", "texto"));

        assertTrue(error.contains("Ocurrió un problema"));
        assertTrue(error.contains("No se pudo completar la operación"));
        assertTrue(error.contains("Envía"));
        assertTrue(resultado.contains("modificación"));
    }
}
