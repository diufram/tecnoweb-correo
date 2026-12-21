package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ComandoTest {
    private static Comando leer(String asunto) {
        return Comando.desde(asunto, "");
    }

    private static ErrorComando falla(String asunto) {
        return assertThrows(ErrorComando.class, () -> leer(asunto));
    }

    @Test
    void leeUnComandoSinParametros() {
        Comando comando = leer("  help  [   ] ; ");

        assertEquals("HELP", comando.nombre());
        assertTrue(comando.parametros().isEmpty());
    }

    @Test
    void elNombreSeNormalizaAMayusculasYLasClavesAMinusculas() {
        Comando comando = leer("list_usuario[ Buscar = \"ana\" ]");

        assertEquals("LIST_USUARIO", comando.nombre());
        assertEquals("ana", comando.valor("buscar"));
    }

    @Test
    void leeCadaTipoDeValor() {
        Comando comando = leer("INSERT_X[nombre=\"Ana\", edad=20, saldo=-3, sla=4.5, activo=true, baja=FALSE, "
                + "desde=2026-12-01]");

        assertEquals("Ana", comando.valor("nombre"));
        assertEquals(20L, comando.valor("edad"));
        assertEquals(-3L, comando.valor("saldo"));
        assertEquals(4.5, comando.valor("sla"));
        assertEquals(true, comando.valor("activo"));
        assertEquals(false, comando.valor("baja"));
        assertEquals(LocalDate.of(2026, 12, 1), comando.valor("desde"));
    }

    @Test
    void conservaElOrdenDeLosParametros() {
        Comando comando = leer("X[b=1, a=2, c=3]");

        assertEquals(List.of("b", "a", "c"), List.copyOf(comando.parametros().keySet()));
    }

    @Test
    void lasComillasPermitenComasCorchetesYSecuenciasDeEscape() {
        Comando comando = leer("X[texto=\"a, b] c\", otro=\"dijo \\\"hola\\\" \\\\ fin\"]");

        assertEquals("a, b] c", comando.valor("texto"));
        assertEquals("dijo \"hola\" \\ fin", comando.valor("otro"));
    }

    @Test
    void leeListasDeUnSoloTipo() {
        Comando comando = leer("INSERT_USUARIO[categoria_ids=[1, 3,4], prioridad_codigos=[\"ALTA\",\"MEDIA\"], "
                + "vacia=[]]");

        assertEquals(List.of(1L, 3L, 4L), comando.valor("categoria_ids"));
        assertEquals(List.of("ALTA", "MEDIA"), comando.valor("prioridad_codigos"));
        assertEquals(List.of(), comando.valor("vacia"));
    }

    @Test
    void arrobaCuerpoTomaElTextoDelCuerpoDelCorreo() {
        Comando comando = Comando.desde("INSERT_FAQ[pregunta=\"¿Cómo subo una tarea?\", respuesta=@cuerpo]",
                "  Entra al curso y pulsa Añadir.  ");

        assertEquals("Entra al curso y pulsa Añadir.", comando.valor("respuesta"));
    }

    @Test
    void arrobaCuerpoSinTextoEnElCorreoEsUnError() {
        ErrorComando error = assertThrows(ErrorComando.class,
                () -> Comando.desde("INSERT_FAQ[respuesta=@cuerpo]", "   "));

        assertTrue(error.getMessage().contains("@cuerpo"));
        assertTrue(error.getMessage().contains("no tiene texto"));
    }

    @Test
    void unParametroAusenteDevuelveNulo() {
        assertNull(leer("X[a=1]").valor("b"));
    }

    @Test
    void rechazaAsuntosMalFormados() {
        for (String asunto : List.of("", "hola necesito ayuda", "X", "X[", "X[a=1", "X[a=1]]", "X[a=\"sin cerrar]",
                "X[a=\"\\q\"]", "X[a=1 b=2]", "X[=1]", "X[a]", "X[a=]", "X[a=,b=1]", "X[a=12abc]", "X[a=1.2.3]",
                "X[a=2026-02-30]", "X[a=99999999999999999999]", "X[a=nulo]", "X[a=@otra]", "X[a=[1,\"x\"][]")) {
            assertThrows(ErrorComando.class, () -> leer(asunto), asunto);
        }
    }

    @Test
    void unaClaveRepetidaSeRechaza() {
        assertEquals("El parámetro 'id' está repetido.", falla("VIEW_X[id=1, id=2]").getMessage());
    }

    @Test
    void unaFechaQueNoExisteEnElCalendarioSeRechaza() {
        assertTrue(falla("X[desde=2026-02-30]").getMessage().contains("Fecha no válida"));
    }

    @Test
    void unaListaNoAdmiteFechas() {
        assertTrue(falla("X[a=[2026-12-01]]").getMessage().contains("no fechas"));
    }

    @Test
    void verificarParametrosAceptaLosDefinidosYRechazaLosDemas() {
        Comando comando = leer("VIEW_CATEGORIA[id=1, color=\"rojo\"]");

        comando.verificarParametros("id", "color");
        ErrorComando error = assertThrows(ErrorComando.class, () -> comando.verificarParametros("id"));

        assertEquals("El parámetro 'color' no existe en el comando VIEW_CATEGORIA. Parámetros disponibles: id.",
                error.getMessage());
    }

    @Test
    void unComandoSinParametrosDefinidosDiceQueNoLosRecibe() {
        ErrorComando error = assertThrows(ErrorComando.class,
                () -> leer("HELP[nombre=\"X\"]").verificarParametros());

        assertEquals("El comando HELP no recibe parámetros.", error.getMessage());
    }

    @Test
    void tieneFormatoDevuelveSiElAsuntoEsUnComandoSinLanzarExcepcion() {
        assertTrue(Comando.tieneFormato("HELP[]"));
        assertTrue(Comando.tieneFormato("  list_usuario[ activo=true ]  "));
        assertTrue(Comando.tieneFormato("INSERT_FAQ[respuesta=@cuerpo]"));
        assertFalse(Comando.tieneFormato("Oferta de la semana"));
        assertFalse(Comando.tieneFormato("Re: HELP[]"));
        assertFalse(Comando.tieneFormato("HELP[*]"));
        assertFalse(Comando.tieneFormato(""));
        assertFalse(Comando.tieneFormato(null));
    }

    @Test
    void unTextoLibreExplicaLaFormaEsperadaDelAsunto() {
        assertEquals("El asunto debe tener la forma COMANDO[clave=valor, ...]. Envía HELP[] para ver los comandos "
                + "disponibles.", falla("hola necesito ayuda").getMessage());
    }

    @Test
    void unAsuntoQueNoEmpiezaConElNombreDelComandoDaUnEjemplo() {
        assertEquals("El asunto debe empezar con el nombre del comando, por ejemplo HELP[].",
                falla("[a=1]").getMessage());
    }

    @Test
    void unParametroSinIgualExplicaLaForma() {
        assertTrue(falla("X[ci]").getMessage().contains("clave=valor"));
    }

    @Test
    void unValorSeguidoDeAlgoInesperadoSugiereRevisarComillasYComas() {
        ErrorComando error = falla("REGISTRAR[ci=\"123\" nombre=\"Ana\"]");

        assertTrue(error.getMessage().contains("se esperaba ',' o ']'"));
        assertTrue(error.getMessage().contains("comillas"));
    }

    @Test
    void unParametroSinValorLoDice() {
        assertEquals("El parámetro 'ci' no tiene valor.", falla("VIEW_X[ci=]").getMessage());
    }

    @Test
    void unNullEscritoAManoSeRechazaConLosValoresAdmitidos() {
        assertTrue(falla("UPDATE_X[id=1, nombre=null]").getMessage().contains("Valor no válido 'null'"));
    }
}
