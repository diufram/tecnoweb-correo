package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seeders.RolSeeder;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ProcesadorDeComandosTest {
    private static BaseDeDatosDePrueba baseDeDatos;

    private final RegistradorDeComandos registrador = new RegistradorDeComandos();
    private final ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador);

    @BeforeAll
    static void abrirLaBaseConDosUsuarios() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
        new RolSeeder(new Logger("TEST", List.of())).sembrarSiNoExiste();
        crearUsuario("1111111", "director@correo.com", "DIR");
        crearUsuario("2222222", "docente@correo.com", "DOC");
        Usuario inactivo = crearUsuario("3333333", "exdirector@correo.com", "DIR");
        inactivo.setActivo(false);
        inactivo.actualizar();
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    ProcesadorDeComandosTest() {
        registrador.comando("registrar_solicitante").publico()
                .uso("REGISTRAR_SOLICITANTE[nombre:string]")
                .ejecuta((comando, remitente) -> new Respuesta.Mensaje("Registrado " + comando.valor("nombre"), ""));
        registrador.comando("listar_usuario").roles(RolSistema.DIRECTOR)
                .uso("LISTAR_USUARIO[]")
                .ejecuta((comando, remitente) -> new Respuesta.Mensaje("Lista para " + remitente, ""));
    }

    @Test
    void ejecutaUnComandoPublicoSinNecesitarUsuario() {
        Respuesta respuesta = procesador.procesar("REGISTRAR_SOLICITANTE[nombre=\"Ana\"]", "", "nadie@correo.com");

        assertEquals("Registrado Ana", respuesta.titulo());
    }

    @Test
    void ejecutaUnComandoRestringidoCuandoElRolEstaPermitido() {
        Respuesta respuesta = procesador.procesar("listar_usuario[]", "", "director@correo.com");

        assertEquals("Lista para director@correo.com", respuesta.titulo());
    }

    @Test
    void rechazaUnRolNoPermitido() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar("LISTAR_USUARIO[]", "", "docente@correo.com"));
    }

    @Test
    void rechazaAUnUsuarioDesactivadoAunqueSuRolEstePermitido() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar("LISTAR_USUARIO[]", "", "exdirector@correo.com"));
    }

    @Test
    void rechazaAUnRemitenteNoRegistrado() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar("LISTAR_USUARIO[]", "", "nadie@correo.com"));
    }

    @Test
    void rechazaUnComandoQueNoExiste() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> procesador.procesar("INVENTADO[]", "", "x@y.com"));

        assertTrue(error.getMessage().contains("INVENTADO"));
    }

    @Test
    void rechazaUnAsuntoConFormatoIncorrecto() {
        assertThrows(ErrorComando.class, () -> procesador.procesar("hola necesito ayuda", "", "x@y.com"));
    }

    @Test
    void ayudaListaLosComandosRegistradosConSuAccesoYUso() {
        Respuesta.Tabla ayuda = (Respuesta.Tabla) procesador.procesar("HELP[]", "", "nadie@correo.com");

        assertEquals("Ayuda de Comandos", ayuda.titulo());
        assertEquals(List.of("Comando", "Acceso", "Uso"), ayuda.encabezados());
        assertEquals(3, ayuda.filas().size());
        assertEquals(List.of("LISTAR_USUARIO", "DIRECTOR", "LISTAR_USUARIO[]"), ayuda.filas().get(1));
        assertEquals(List.of("REGISTRAR_SOLICITANTE", "Público", "REGISTRAR_SOLICITANTE[nombre:string]"),
                ayuda.filas().get(2));
    }

    @Test
    void ayudaNoRecibeParametros() {
        ErrorComando error = assertThrows(ErrorComando.class,
                () -> procesador.procesar("HELP[nombre=\"X\"]", "", "nadie@correo.com"));

        assertEquals("El comando HELP no recibe parámetros.", error.getMessage());
    }

    @Test
    void elCuerpoDelCorreoLlegaALosParametrosQueLoPiden() {
        registrador.comando("INSERT_FAQ").publico().uso("INSERT_FAQ[respuesta:string]")
                .ejecuta((comando, remitente) -> new Respuesta.Mensaje("Guardada", (String) comando.valor("respuesta")));

        Respuesta respuesta = procesador.procesar("INSERT_FAQ[respuesta=@cuerpo]", "Texto del cuerpo", "x@y.com");

        assertEquals("Texto del cuerpo", ((Respuesta.Mensaje) respuesta).subtitulo());
    }

    @Test
    void noPermiteRegistrarDosVecesElMismoComando() {
        assertThrows(IllegalStateException.class,
                () -> registrador.comando("LISTAR_USUARIO").publico().ejecuta((comando, remitente) -> null));
    }

    private static Usuario crearUsuario(String ci, String correo, String codigoDeRol) {
        Usuario usuario = new Usuario();
        usuario.setCi(ci);
        usuario.setCorreo(correo);
        usuario.setNombre("Nombre");
        usuario.setRol(Rol.buscarPorCodigo(codigoDeRol).orElseThrow());
        return usuario.crear();
    }
}
