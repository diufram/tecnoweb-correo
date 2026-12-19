package com.tecnoweb.correo.core.comandos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ProcesadorDeComandosTest {
    private final RegistradorDeComandos registrador = new RegistradorDeComandos();
    private final ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador, usuarios());

    ProcesadorDeComandosTest() {
        registrador.comando("registrar_solicitante").publico()
                .uso("REGISTRAR_SOLICITANTE[nombre: texto]")
                .ejecuta((comando, remitente) -> new Respuesta.Mensaje("Registrado " + comando.valor(0), ""));
        registrador.comando("listar_usuario").roles(RolSistema.DIRECTOR)
                .uso("LISTAR_USUARIO[*]")
                .ejecuta((comando, remitente) -> new Respuesta.Mensaje("Lista para " + remitente, ""));
    }

    @Test
    void ejecutaUnComandoPublicoSinNecesitarUsuario() {
        Respuesta respuesta = procesador.procesar("REGISTRAR_SOLICITANTE[\"Ana\"]", "nadie@correo.com");

        assertEquals("Registrado Ana", respuesta.titulo());
    }

    @Test
    void ejecutaUnComandoRestringidoCuandoElRolEstaPermitido() {
        Respuesta respuesta = procesador.procesar("listar_usuario[*]", "director@correo.com");

        assertEquals("Lista para director@correo.com", respuesta.titulo());
    }

    @Test
    void rechazaUnRolNoPermitido() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar("LISTAR_USUARIO[*]", "docente@correo.com"));
    }

    @Test
    void rechazaAUnRemitenteNoRegistrado() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar("LISTAR_USUARIO[*]", "nadie@correo.com"));
    }

    @Test
    void rechazaUnComandoQueNoExiste() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> procesador.procesar("INVENTADO[*]", "x@y.com"));

        assertTrue(error.getMessage().contains("INVENTADO"));
    }

    @Test
    void rechazaUnAsuntoConFormatoIncorrecto() {
        assertThrows(ErrorComando.class, () -> procesador.procesar("hola necesito ayuda", "x@y.com"));
    }

    @Test
    void ayudaListaLosComandosRegistradosConSuAccesoYUso() {
        Respuesta.Tabla ayuda = (Respuesta.Tabla) procesador.procesar("AYUDA[*]", "nadie@correo.com");

        assertEquals("Ayuda de Comandos", ayuda.titulo());
        assertEquals(List.of("Comando", "Acceso", "Uso"), ayuda.encabezados());
        assertEquals(3, ayuda.filas().size());
        assertEquals(List.of("LISTAR_USUARIO", "DIRECTOR", "LISTAR_USUARIO[*]"), ayuda.filas().get(1));
        assertEquals(List.of("REGISTRAR_SOLICITANTE", "Público", "REGISTRAR_SOLICITANTE[nombre: texto]"),
                ayuda.filas().get(2));
    }

    @Test
    void noPermiteRegistrarDosVecesElMismoComando() {
        assertThrows(IllegalStateException.class,
                () -> registrador.comando("LISTAR_USUARIO").publico().ejecuta((comando, remitente) -> null));
    }

    private static UsuarioRepositorio usuarios() {
        return new UsuarioRepositorio(null) {
            @Override
            public Optional<Usuario> buscarPorCorreo(String correo) {
                return switch (correo) {
                    case "director@correo.com" -> Optional.of(usuarioConRol("DIRECTOR"));
                    case "docente@correo.com" -> Optional.of(usuarioConRol("DOCENTE"));
                    default -> Optional.empty();
                };
            }
        };
    }

    private static Usuario usuarioConRol(String nombreDeRol) {
        Rol rol = new Rol();
        rol.setNombre(nombreDeRol);
        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        return usuario;
    }
}
