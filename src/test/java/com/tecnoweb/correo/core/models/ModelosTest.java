package com.tecnoweb.correo.core.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ModelosTest {
    private static final String CI = "1234567";

    private static BaseDeDatosDePrueba baseDeDatos;

    @BeforeAll
    static void abrirLaBase() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    @BeforeEach
    void dejarUnUsuarioConSuRol() {
        baseDeDatos.limpiar();
        Rol rol = new Rol();
        rol.setCodigo("EST");
        rol.setNombre("ESTUDIANTE");
        rol.setDescripcion("Estudiante");
        rol.crear();
        Usuario usuario = new Usuario();
        usuario.setCi(CI);
        usuario.setRol(rol);
        usuario.setNombre("Ana");
        usuario.setCorreo("ana@correo.com");
        usuario.crear();
    }

    @Test
    void crearDevuelveElModeloConLosValoresQuePusoLaBase() {
        Categoria categoria = new Categoria();
        categoria.setNombre("Redes");

        Categoria creada = categoria.crear();

        assertNotNull(creada.getId());
        assertTrue(creada.isActivo());
        assertNotNull(creada.getFechaCreacion());
        assertNotNull(creada.getFechaActualizacion());
    }

    @Test
    void actualizarDevuelveElModeloConLaFechaDeActualizacionNueva() {
        Categoria creada = nuevaCategoria("Redes");
        creada.setDescripcion("Todo sobre redes");

        Categoria actualizada = creada.actualizar();

        assertEquals("Todo sobre redes", actualizada.getDescripcion());
        assertEquals(creada.getId(), actualizada.getId());
        assertFalse(actualizada.getFechaActualizacion().isBefore(creada.getFechaActualizacion()));
        assertEquals(creada.getFechaCreacion(), actualizada.getFechaCreacion());
    }

    @Test
    void buscaYEliminaPorSuLlave() {
        Categoria creada = nuevaCategoria("Redes");

        assertTrue(Categoria.buscarPorId(creada.getId()).isPresent());
        assertTrue(Categoria.buscarPorNombre("redes").isPresent());
        assertTrue(creada.eliminar());
        assertFalse(creada.eliminar());
        assertTrue(Categoria.buscarPorId(creada.getId()).isEmpty());
    }

    @Test
    void elUsuarioCargaSuRolSoloCuandoSePide() {
        Usuario usuario = Usuario.buscarPorCi(CI).orElseThrow();

        assertEquals("EST", usuario.getRolCodigo());
        assertEquals("ESTUDIANTE", usuario.getRol().getNombre());
    }

    @Test
    void asignarUnRolActualizaSuCodigoYAlRevesTambien() {
        Usuario usuario = new Usuario();
        Rol rol = new Rol();
        rol.setCodigo("DIR");

        usuario.setRol(rol);

        assertEquals("DIR", usuario.getRolCodigo());
        usuario.setRolCodigo("EST");
        assertEquals("ESTUDIANTE", usuario.getRol().getNombre());
    }

    @Test
    void unaRelacionOpcionalSinValorDevuelveNulo() {
        Ticket ticket = nuevoTicket("T-1");

        assertNull(ticket.getTecnicoAsignado());
        assertEquals("Ana", ticket.getSolicitante().getNombre());
        assertEquals("Alta", ticket.getPrioridad().getNombre());
    }

    @Test
    void unaRelacionOpcionalConValorCargaElModelo() {
        Ticket ticket = nuevoTicket("T-1");
        ticket.setTecnicoAsignado(Usuario.buscarPorCi(CI).orElseThrow());

        Ticket actualizado = ticket.actualizar();

        assertEquals(CI, actualizado.getTecnicoAsignadoCi());
        assertEquals("Ana", actualizado.getTecnicoAsignado().getNombre());
    }

    @Test
    void lasTablasDeAsociacionSeIdentificanPorSuLlaveCompuesta() {
        Categoria categoria = nuevaCategoria("Redes");
        UsuarioCategoria asociacion = new UsuarioCategoria();
        asociacion.setUsuario(Usuario.buscarPorCi(CI).orElseThrow());
        asociacion.setCategoria(categoria);

        UsuarioCategoria creada = asociacion.crear();

        assertNotNull(creada.getAsignadoEn());
        assertEquals("Redes", creada.getCategoria().getNombre());
        assertTrue(UsuarioCategoria.buscarPorId(CI, categoria.getId()).isPresent());
        assertTrue(creada.eliminar());
        assertTrue(UsuarioCategoria.listar().isEmpty());
    }

    @Test
    void guardaYLeeLosDatosJsonDeUnaNotificacion() {
        Notificacion notificacion = new Notificacion();
        notificacion.setTipo("TICKET");
        notificacion.setTitulo("Nuevo");
        notificacion.setMensaje("Hay un ticket nuevo");
        notificacion.setDatos("{\"ticket\":\"T-1\"}");

        Notificacion creada = notificacion.crear();

        assertEquals("{\"ticket\": \"T-1\"}", creada.getDatos());
    }

    @Test
    void unaTablaConValoresPorDefectoLosAplica() {
        InteraccionBot interaccion = new InteraccionBot();

        InteraccionBot creada = interaccion.crear();

        assertEquals("NO_RESUELTO", creada.getEstado());
        assertNull(creada.getUsuarioCi());
    }

    private Categoria nuevaCategoria(String nombre) {
        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        return categoria.crear();
    }

    private Ticket nuevoTicket(String codigo) {
        Prioridad prioridad = new Prioridad();
        prioridad.setCodigo("ALT");
        prioridad.setNombre("Alta");
        prioridad.setPesoNivel(1);
        prioridad.setSlaHorasResolucion(24);
        prioridad.crear();
        Ticket ticket = new Ticket();
        ticket.setCodigo(codigo);
        ticket.setSolicitanteCi(CI);
        ticket.setPrioridadCodigo("ALT");
        ticket.setAsunto("Sin internet");
        ticket.setDescripcion("No funciona");
        return ticket.crear();
    }
}
