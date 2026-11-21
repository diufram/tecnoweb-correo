package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.validacion.ReglaNegocioError;
import com.tecnoweb.correo.core.validacion.TipoCampo;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ComandosServicioTest {

    private static final Map<String, String> ROLES = Map.of("director@correo.com", "DIRECTOR");

    private final ProveedorRoles proveedor = correo -> Optional.ofNullable(ROLES.get(correo));
    private final ComandosServicioFalso servicio = new ComandosServicioFalso(proveedor);

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return servicio.ejecutar(AnalizadorLexico.leerComando(comando).conRemitente(remitente));
    }

    @Test
    void comandoPublicoSeEjecutaConUnRemitenteNoRegistrado() {
        RespuestaDTO respuesta = ejecutar("visitante@correo.com", "SALUDAR[nombre=\"Ana\"]");

        assertNull(respuesta.getError());
        assertEquals("Hola Ana", respuesta.getDatos()[0][0]);
    }

    @Test
    void remitenteSinElRolRecibeElMensajeDePermiso() {
        RespuestaDTO respuesta = ejecutar("visitante@correo.com", "BORRAR[id=1]");

        assertEquals("No tienes permiso para ejecutar este comando.\nUso: BORRAR[id: entero]", respuesta.getError());
    }

    @Test
    void elPermisoSeRevisaAntesQueLosCampos() {
        RespuestaDTO respuesta = ejecutar("visitante@correo.com", "BORRAR[*]");

        assertTrue(respuesta.getError().startsWith("No tienes permiso"));
    }

    @Test
    void errorDeValidacionIncluyeLaLineaUso() {
        RespuestaDTO respuesta = ejecutar("director@correo.com", "BORRAR[id=\"1\"]");

        assertEquals("El campo 'id' debe ser un número entero.\nUso: BORRAR[id: entero]", respuesta.getError());
    }

    @Test
    void errorDeNegocioDelServicioSeConvierteEnRespuesta() {
        RespuestaDTO respuesta = ejecutar("director@correo.com", "BORRAR[id=9]");

        assertEquals("No se encontró el registro con id 9.\nUso: BORRAR[id: entero]", respuesta.getError());
    }

    @Test
    void elServicioSoloAtiendeSusComandos() {
        assertTrue(servicio.atiende("SALUDAR"));
        assertFalse(servicio.atiende("INVENTAR"));
        assertThrows(IllegalArgumentException.class, () -> ejecutar("director@correo.com", "INVENTAR[*]"));
    }

    @Test
    void usoSeGeneraDesdeElEsquema() {
        Comando listar = Comando.de("LISTAR_X")
                .campo("rol", TipoCampo.TEXTO)
                .campo("activo", TipoCampo.BOOLEANO)
                .ejecuta(s -> null);
        Comando todos = Comando.de("LISTAR_Y").ejecuta(s -> null);
        Comando obligatorios = Comando.de("CREAR_Z")
                .campo("nombre", TipoCampo.TEXTO).obligatorio()
                .campo("correo", TipoCampo.CORREO)
                .ejecuta(s -> null);

        assertEquals("LISTAR_X[*] o LISTAR_X[rol?: texto, activo?: booleano]", listar.uso());
        assertEquals("LISTAR_Y[*]", todos.uso());
        assertEquals("CREAR_Z[nombre: texto, correo?: correo]", obligatorios.uso());
    }

    @Test
    void ayudaMuestraSoloLosComandosQueElRemitentePuedeUsar() {
        List<ComandosServicio> servicios = new java.util.ArrayList<>();
        AyudaServicio ayuda = new AyudaServicio(() -> (Collection<ComandosServicio>) servicios, proveedor);
        servicios.add(ayuda);
        servicios.add(servicio);

        String[][] visitante = ayuda.ejecutar(AnalizadorLexico.leerComando("AYUDA[*]").conRemitente("visitante@correo.com")).getDatos();
        String[][] director = ayuda.ejecutar(AnalizadorLexico.leerComando("AYUDA[*]").conRemitente("director@correo.com")).getDatos();

        assertEquals(3, visitante.length);
        assertEquals("AYUDA", visitante[1][0]);
        assertEquals("SALUDAR", visitante[2][0]);
        assertEquals(4, director.length);
        assertEquals("BORRAR", director[3][0]);
    }

    /** Servicio con dos comandos de ejemplo: uno público y uno solo para el Director. */
    private static final class ComandosServicioFalso extends ComandosServicio {

        private final ProveedorRoles proveedorRoles;

        ComandosServicioFalso(ProveedorRoles proveedorRoles) {
            this.proveedorRoles = proveedorRoles;
        }

        @Override
        public List<Comando> comandos() {
            return List.of(
                    Comando.de("SALUDAR")
                            .acceso(Acceso.PUBLICO)
                            .campo("nombre", TipoCampo.TEXTO).obligatorio()
                            .ejecuta(s -> new RespuestaDTO("Saludo",
                                    new String[][] {{"Hola " + s.parametros().texto("nombre")}}, null)),
                    Comando.de("BORRAR")
                            .acceso(Acceso.roles("DIRECTOR"))
                            .campo("id", TipoCampo.ENTERO).obligatorio()
                            .ejecuta(s -> {
                                throw new ReglaNegocioError(
                                        "No se encontró el registro con id " + s.parametros().entero("id") + ".");
                            }));
        }

        @Override
        protected Optional<String> rolActivoDe(String correo) {
            return proveedorRoles.rolActivoDe(correo);
        }
    }
}
