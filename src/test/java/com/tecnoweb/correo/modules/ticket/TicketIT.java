package com.tecnoweb.correo.modules.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.database.seeders.RolSeeder;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.core.email.SmtpServicio;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import com.tecnoweb.correo.modules.asignacion.AsignacionServicio;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.faq.FaqRepositorio;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.notificacion.NotificacionRepositorio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TicketIT {
    private static final String DOMINIO = "@integracion.test";
    private static final String MARCA = "IT-";
    private static final String SIN_PERMISO = "No tienes permiso sobre este ticket.";

    private final List<String> correosEnviados = new ArrayList<>();
    private final SmtpServicio smtp = new SmtpServicio() {
        @Override
        public void enviarNotificacion(String email, String asunto, String cuerpo) {
            correosEnviados.add(email + "|" + asunto);
        }
    };

    private final UsuarioRepositorio usuarios = new UsuarioRepositorio();
    private final CategoriaRepositorio categorias = new CategoriaRepositorio();
    private final ConversacionRepositorio conversaciones = new ConversacionRepositorio();
    private final AsignacionRepositorio asignaciones = new AsignacionRepositorio();
    private final TicketRepositorio tickets = new TicketRepositorio();
    private final NotificacionServicio notificaciones =
            new NotificacionServicio(new NotificacionRepositorio(), asignaciones, smtp);
    private final AnalizadorLexico analizador = new AnalizadorLexico(new UsuarioServicio(usuarios),
            new RolServicio(new RolRepositorio()), new FaqServicio(new FaqRepositorio()),
            new CategoriaServicio(categorias),
            new TicketServicio(tickets, conversaciones, usuarios, asignaciones, categorias, notificaciones),
            new AsignacionServicio(tickets, usuarios, asignaciones, notificaciones), notificaciones, null, null, null);

    private String director;
    private String tecnico;
    private String otroTecnico;
    private String solicitante;
    private String otroSolicitante;
    private Long tecnicoId;
    private Long otroTecnicoId;

    @BeforeAll
    static void exigirBaseDeDatos() {
        boolean disponible;
        try {
            ConexionBd.getGestorEntidades().close();
            disponible = true;
        } catch (Throwable ex) {
            disponible = false;
        }
        assumeTrue(disponible, "No hay conexión a la base de datos del .env");
        RolSeeder.sembrarSiNoExiste();
    }

    @BeforeEach
    void crearUsuarios() {
        director = crearUsuario(RolSistema.DIRECTOR);
        tecnico = crearUsuario(RolSistema.TECNICO);
        otroTecnico = crearUsuario(RolSistema.TECNICO);
        solicitante = crearUsuario(RolSistema.DOCENTE);
        otroSolicitante = crearUsuario(RolSistema.ESTUDIANTE);
        tecnicoId = usuarios.buscarPorCorreo(tecnico).orElseThrow().getId();
        otroTecnicoId = usuarios.buscarPorCorreo(otroTecnico).orElseThrow().getId();
    }

    @AfterEach
    void borrarDatosDePrueba() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            gestor.getTransaction().begin();
            String ticketsDePrueba = "SELECT t FROM Ticket t WHERE t.solicitante.correo LIKE :patron";
            gestor.createQuery("DELETE FROM Notificacion n WHERE n.destinatarioCorreo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Asignacion a WHERE a.ticket IN (" + ticketsDePrueba + ")")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Mensaje m WHERE m.conversacion IN "
                            + "(SELECT c FROM Conversacion c WHERE c.correoRemitente LIKE :patron)")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Ticket t WHERE t.solicitante.correo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Conversacion c WHERE c.correoRemitente LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Categoria c WHERE c.nombre LIKE :marca")
                    .setParameter("marca", MARCA + "%").executeUpdate();
            gestor.createQuery("DELETE FROM Usuario u WHERE u.correo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.getTransaction().commit();
        } finally {
            gestor.close();
        }
    }

    @Test
    void cicloCompletoDelTicketConSusNotificaciones() {
        Long conversacionId = crearConversacion(solicitante);
        Categoria categoria = crearCategoria();

        RespuestaDTO creado = ejecutar(solicitante, "CREAR_TICKET[" + conversacionId + ", \"Sin acceso\", \"No entro\"]");
        Long ticketId = Long.valueOf(creado.getDatos()[1][0]);
        assertNull(creado.getError());
        assertEquals("nuevo", estadoDe(ticketId));
        assertEquals("escalada", conversaciones.buscarPorId(conversacionId).orElseThrow().getEstado());

        RespuestaDTO asignado = ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]");
        assertNull(asignado.getError());
        assertEquals("no", asignado.getDatos()[1][3]);
        assertEquals("asignado", estadoDe(ticketId));

        assertNull(ejecutar(tecnico, "RESPONDER_TICKET[" + ticketId + ", \"Prueba de nuevo\"]").getError());
        assertEquals("pendiente", estadoDe(ticketId));
        assertEquals(List.of("tecnico"), emisoresDeMensajes(conversacionId));

        assertNull(ejecutar(solicitante, "RESPONDER_TICKET[" + ticketId + ", \"Sigue igual\"]").getError());
        assertEquals("en_proceso", estadoDe(ticketId));
        assertEquals(List.of("tecnico", "docente"), emisoresDeMensajes(conversacionId));

        assertNull(ejecutar(tecnico, "CLASIFICAR_TICKET[" + ticketId + ", " + categoria.getId() + "]").getError());
        assertEquals(categoria.getId(), tickets.buscarPorId(ticketId).orElseThrow().getCategoria().getId());

        RespuestaDTO resuelto = ejecutar(tecnico, "RESOLVER_TICKET[" + ticketId + "]");
        assertNull(resuelto.getError());
        assertEquals("resuelto", estadoDe(ticketId));
        assertNotNull(tickets.buscarPorId(ticketId).orElseThrow().getFechaResuelto());

        assertNull(ejecutar(solicitante, "CERRAR_TICKET[" + ticketId + "]").getError());
        assertEquals("cerrado", estadoDe(ticketId));

        String asunto = "[Ticket #" + ticketId + "] Sin acceso";
        assertEquals(List.of(
                solicitante + "|" + asunto,
                solicitante + "|" + asunto,
                tecnico + "|" + asunto,
                solicitante + "|" + asunto,
                tecnico + "|" + asunto,
                solicitante + "|" + asunto,
                tecnico + "|" + asunto), correosEnviados);
        RespuestaDTO listadas = ejecutar(director, "LISTAR_NOTIFICACION[" + ticketId + "]");
        assertNull(listadas.getError());
        assertEquals(8, listadas.getDatos().length);
        assertTrue(Arrays.stream(listadas.getDatos()).skip(1).allMatch(fila -> fila[3].equals(asunto)));
    }

    @Test
    void reasignarDejaLaAsignacionAnteriorComoReasignadaYNoCambiaElEstado() {
        Long ticketId = crearTicketAsignado();

        RespuestaDTO reasignado = ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + otroTecnicoId + "]");
        RespuestaDTO repetido = ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + otroTecnicoId + "]");

        assertNull(reasignado.getError());
        assertEquals("sí", reasignado.getDatos()[1][3]);
        assertEquals("asignado", estadoDe(ticketId));
        assertEquals(List.of("reasignada", "activa"), estadosDeAsignaciones(ticketId));
        assertTrue(asignaciones.esTecnicoAsignado(ticketId, otroTecnico));
        assertFalse(asignaciones.esTecnicoAsignado(ticketId, tecnico));
        assertTrue(repetido.getError().startsWith("El ticket ya está asignado a ese técnico."));
        Long solicitanteId = usuarios.buscarPorCorreo(solicitante).orElseThrow().getId();
        assertTrue(ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + solicitanteId + "]").getError()
                .startsWith("El usuario " + solicitanteId + " no es un técnico."));
    }

    @Test
    void losPermisosDependenDelRolYDeLaRelacionConElTicket() {
        Long conversacionAjena = crearConversacion(otroSolicitante);
        Long ticketId = crearTicketAsignado();

        assertTrue(ejecutar("visitante-" + UUID.randomUUID() + DOMINIO,
                "CREAR_TICKET[" + conversacionAjena + ", \"Asunto valido\", \"Detalle valido\"]").getError()
                .startsWith("No tienes permiso para ejecutar este comando."));
        assertTrue(ejecutar(solicitante, "CREAR_TICKET[" + conversacionAjena + ", \"Asunto valido\", \"Detalle valido\"]").getError()
                .startsWith("No se encontró la conversación " + conversacionAjena));
        assertTrue(ejecutar(otroTecnico, "RESOLVER_TICKET[" + ticketId + "]").getError().startsWith(SIN_PERMISO));
        assertTrue(ejecutar(otroTecnico, "CLASIFICAR_TICKET[" + ticketId + ", 1]").getError()
                .startsWith(SIN_PERMISO));
        assertTrue(ejecutar(otroTecnico, "RESPONDER_TICKET[" + ticketId + ", \"Mensaje de prueba\"]").getError()
                .startsWith(SIN_PERMISO));
        assertTrue(ejecutar(otroSolicitante, "RESPONDER_TICKET[" + ticketId + ", \"Mensaje de prueba\"]").getError()
                .startsWith(SIN_PERMISO));
        assertTrue(ejecutar(otroSolicitante, "CERRAR_TICKET[" + ticketId + "]").getError().startsWith(SIN_PERMISO));
        assertTrue(ejecutar(tecnico, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]").getError()
                .startsWith("No tienes permiso para ejecutar este comando."));
    }

    @Test
    void lasTransicionesDeEstadoSeRespetan() {
        Long ticketId = crearTicketAsignado();

        assertTrue(ejecutar(solicitante, "CERRAR_TICKET[" + ticketId + "]").getError()
                .startsWith("Solo se puede cerrar un ticket resuelto."));
        assertNull(ejecutar(tecnico, "RESOLVER_TICKET[" + ticketId + "]").getError());
        assertTrue(ejecutar(tecnico, "RESOLVER_TICKET[" + ticketId + "]").getError()
                .startsWith("Solo se puede resolver un ticket asignado, en proceso o pendiente."));
        assertTrue(ejecutar(solicitante, "RESPONDER_TICKET[" + ticketId + ", \"Mensaje de prueba\"]").getError()
                .startsWith("El ticket está resuelto y no admite respuestas."));
        assertTrue(ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + otroTecnicoId + "]").getError()
                .startsWith("El ticket está resuelto y no admite cambios."));
        assertTrue(ejecutar(solicitante, "CREAR_TICKET[" + conversacionDe(ticketId) + ", \"Asunto valido\", \"Detalle valido\"]").getError()
                .startsWith("La conversación ya tiene un ticket."));
    }

    @Test
    void elTecnicoNoRespondeUnTicketSinAsignarYLaCategoriaDebeEstarActiva() {
        Long conversacionId = crearConversacion(solicitante);
        Long ticketId = Long.valueOf(ejecutar(solicitante,
                "CREAR_TICKET[" + conversacionId + ", \"Asunto\", \"Detalle\"]").getDatos()[1][0]);

        assertTrue(ejecutar(tecnico, "RESPONDER_TICKET[" + ticketId + ", \"Mensaje de prueba\"]").getError()
                .startsWith("El ticket aún no tiene técnico asignado."));

        ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]");
        Categoria inactiva = crearCategoria();
        categorias.desactivar(inactiva.getId());
        assertTrue(ejecutar(tecnico, "CLASIFICAR_TICKET[" + ticketId + ", " + inactiva.getId() + "]").getError()
                .startsWith("La categoría '" + inactiva.getNombre() + "' está inactiva."));
        assertTrue(ejecutar(tecnico, "CLASIFICAR_TICKET[" + ticketId + ", 2000000000]").getError()
                .startsWith("No se encontró la categoría"));
        assertTrue(ejecutar(solicitante, "CREAR_TICKET[2000000000, \"Asunto valido\", \"Detalle valido\"]").getError()
                .startsWith("No se encontró la conversación"));
    }

    private Long crearTicketAsignado() {
        Long conversacionId = crearConversacion(solicitante);
        Long ticketId = Long.valueOf(ejecutar(solicitante,
                "CREAR_TICKET[" + conversacionId + ", \"Asunto\", \"Detalle\"]").getDatos()[1][0]);
        ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]");
        correosEnviados.clear();
        return ticketId;
    }

    private Long conversacionDe(Long ticketId) {
        return tickets.buscarPorId(ticketId).orElseThrow().getConversacion().getId();
    }

    private String estadoDe(Long ticketId) {
        return tickets.buscarPorId(ticketId).orElseThrow().getEstado();
    }

    private List<String> emisoresDeMensajes(Long conversacionId) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            return gestor.createQuery("SELECT m.emisor FROM Mensaje m WHERE m.conversacion.id = :id ORDER BY m.id",
                    String.class).setParameter("id", conversacionId).getResultList();
        } finally {
            gestor.close();
        }
    }

    private List<String> estadosDeAsignaciones(Long ticketId) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            return gestor.createQuery("SELECT a.estado FROM Asignacion a WHERE a.ticket.id = :id ORDER BY a.id",
                    String.class).setParameter("id", ticketId).getResultList();
        } finally {
            gestor.close();
        }
    }

    private Long crearConversacion(String correoRemitente) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            Conversacion conversacion = new Conversacion();
            conversacion.setCorreoRemitente(correoRemitente);
            conversacion.setEstado("abierta");
            gestor.getTransaction().begin();
            gestor.persist(conversacion);
            gestor.getTransaction().commit();
            return conversacion.getId();
        } finally {
            gestor.close();
        }
    }

    private Categoria crearCategoria() {
        Categoria categoria = new Categoria();
        categoria.setNombre(MARCA + UUID.randomUUID());
        categoria.setActivo(true);
        return categorias.crear(categoria);
    }

    private String crearUsuario(RolSistema rol) {
        String correo = "it-" + UUID.randomUUID() + DOMINIO;
        Usuario usuario = new Usuario();
        usuario.setRol(rol.comoRol());
        usuario.setNombre("Prueba");
        usuario.setApellido("Integracion");
        usuario.setCorreo(correo);
        usuario.setContrasenia("x");
        usuario.setActivo(true);
        usuarios.crear(usuario);
        return correo;
    }

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return analizador.analizar(
                new CorreoEntrante(remitente, "Remitente", comando, "<id@correo.com>", List.of(), "", List.of()));
    }
}
