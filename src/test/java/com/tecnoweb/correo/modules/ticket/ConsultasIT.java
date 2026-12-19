package com.tecnoweb.correo.modules.ticket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Faq;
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
import com.tecnoweb.correo.modules.conversacion.ConversacionServicio;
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
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsultasIT {
    private static final String DOMINIO = "@integracion.test";
    private static final String MARCA = "IT-";
    private static final String SIN_PERMISO = "No tienes permiso sobre este ticket.";

    private final SmtpServicio smtp = new SmtpServicio() {
        @Override
        public void enviarNotificacion(String email, String asunto, String cuerpo) {
        }
    };
    private final UsuarioRepositorio usuarios = new UsuarioRepositorio();
    private final CategoriaRepositorio categorias = new CategoriaRepositorio();
    private final FaqRepositorio faqs = new FaqRepositorio();
    private final ConversacionRepositorio conversaciones = new ConversacionRepositorio();
    private final AsignacionRepositorio asignaciones = new AsignacionRepositorio();
    private final TicketRepositorio tickets = new TicketRepositorio();
    private final NotificacionServicio notificaciones =
            new NotificacionServicio(new NotificacionRepositorio(), asignaciones, smtp);
    private final AnalizadorLexico analizador = new AnalizadorLexico(new UsuarioServicio(usuarios),
            new RolServicio(new RolRepositorio()), new FaqServicio(faqs), new CategoriaServicio(categorias),
            new TicketServicio(tickets, conversaciones, usuarios, asignaciones, categorias, notificaciones),
            new AsignacionServicio(tickets, usuarios, asignaciones, notificaciones), notificaciones,
            new ConversacionServicio(conversaciones, tickets, faqs), null, null);

    private String director;
    private String tecnico;
    private String otroTecnico;
    private String solicitante;
    private String otroSolicitante;
    private Long tecnicoId;
    private Long ticketId;
    private Long otroTicketId;
    private Long conversacionId;
    private String asuntoDelTicket;
    private String asuntoDelOtroTicket;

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
    void prepararTickets() {
        director = crearUsuario(RolSistema.DIRECTOR);
        tecnico = crearUsuario(RolSistema.TECNICO);
        otroTecnico = crearUsuario(RolSistema.TECNICO);
        solicitante = crearUsuario(RolSistema.DOCENTE);
        otroSolicitante = crearUsuario(RolSistema.ESTUDIANTE);
        tecnicoId = usuarios.buscarPorCorreo(tecnico).orElseThrow().getId();

        asuntoDelTicket = MARCA + "mio-" + UUID.randomUUID();
        asuntoDelOtroTicket = MARCA + "ajeno-" + UUID.randomUUID();
        conversacionId = crearConversacion(solicitante);
        ticketId = crearTicket(conversacionId, asuntoDelTicket, solicitante);
        otroTicketId = crearTicket(crearConversacion(otroSolicitante), asuntoDelOtroTicket, otroSolicitante);
        ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]");
        ejecutar(tecnico, "RESPONDER_TICKET[" + ticketId + ", \"Hola, buen dia\"]");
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
            gestor.createQuery("DELETE FROM Faq f WHERE f.pregunta LIKE :marca")
                    .setParameter("marca", MARCA + "%").executeUpdate();
            gestor.createQuery("DELETE FROM Usuario u WHERE u.correo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.getTransaction().commit();
        } finally {
            gestor.close();
        }
    }

    @Test
    void cadaRolVeSoloSuBandejaDeTickets() {
        assertEquals(List.of(asuntoDelTicket, asuntoDelOtroTicket), asuntos(ejecutar(director, "LISTAR_TICKET[*]")));
        assertEquals(List.of(asuntoDelTicket), asuntos(ejecutar(tecnico, "LISTAR_TICKET[*]")));
        assertEquals(List.of(asuntoDelTicket), asuntos(ejecutar(solicitante, "LISTAR_TICKET[*]")));
        assertEquals(List.of(asuntoDelOtroTicket), asuntos(ejecutar(otroSolicitante, "LISTAR_TICKET[*]")));
        assertEquals(List.of(), asuntos(ejecutar(otroTecnico, "LISTAR_TICKET[*]")));
        assertTrue(ejecutar("visitante-" + UUID.randomUUID() + DOMINIO, "LISTAR_TICKET[*]").getError()
                .startsWith("No tienes permiso para ejecutar este comando."));
    }

    @Test
    void elListadoDeTicketsMuestraSolicitanteYTecnicoYAdmiteFiltros() {
        Categoria categoria = crearCategoria();
        ejecutar(tecnico, "CLASIFICAR_TICKET[" + ticketId + ", " + categoria.getId() + "]");

        RespuestaDTO listado = ejecutar(director, "LISTAR_TICKET[*]");
        String[] fila = Arrays.stream(listado.getDatos()).filter(f -> f[1].equals(asuntoDelTicket)).findFirst()
                .orElseThrow();

        assertEquals("pendiente", fila[2]);
        assertEquals(categoria.getNombre(), fila[3]);
        assertEquals("Prueba Integracion", fila[4]);
        assertEquals("Prueba Integracion", fila[5]);
        assertEquals(List.of(asuntoDelOtroTicket), asuntos(ejecutar(director, "LISTAR_TICKET[\"nuevo\"]")));
        assertEquals(List.of(asuntoDelTicket), asuntos(ejecutar(director, "LISTAR_TICKET[\"pendiente\", "
                + categoria.getId() + "]")));
        assertEquals(List.of(asuntoDelTicket), asuntos(ejecutar(director, "LISTAR_TICKET[, , " + tecnicoId + "]")));
    }

    @Test
    void losFiltrosInvalidosDelListadoDeTicketsSonRechazados() {
        assertEquals("El estado 'raro' no es válido. Estados válidos: nuevo, asignado, en_proceso, pendiente, "
                + "resuelto, cerrado.", ejecutar(director, "LISTAR_TICKET[\"raro\"]").getError());
        assertTrue(ejecutar(director, "LISTAR_TICKET[, 2000000000]").getError()
                .startsWith("No se encontró la categoría con id 2000000000."));
        assertTrue(ejecutar(tecnico, "LISTAR_TICKET[, , " + tecnicoId + "]").getError()
                .startsWith("Solo el Director puede filtrar por técnico."));
        Long solicitanteId = usuarios.buscarPorCorreo(solicitante).orElseThrow().getId();
        assertTrue(ejecutar(director, "LISTAR_TICKET[, , " + solicitanteId + "]").getError()
                .startsWith("El usuario " + solicitanteId + " no es un técnico."));
    }

    @Test
    void mostrarTicketMuestraDetalleAsignacionesYMensajesSoloASusInvolucrados() {
        for (String autorizado : List.of(director, tecnico, solicitante)) {
            RespuestaDTO detalle = ejecutar(autorizado, "MOSTRAR_TICKET[" + ticketId + "]");

            assertNull(detalle.getError());
            assertEquals("Ticket " + ticketId, detalle.getTitulo());
            assertEquals(asuntoDelTicket, detalle.getCamposResumen().get("Asunto"));
            assertTrue(detalle.getCamposResumen().get("Asignación 1").contains("activa"));
            assertEquals("tecnico", detalle.getDatos()[1][1]);
            assertEquals("Hola, buen dia", detalle.getDatos()[1][2]);
        }
        assertTrue(ejecutar(otroTecnico, "MOSTRAR_TICKET[" + ticketId + "]").getError().startsWith(SIN_PERMISO));
        assertTrue(ejecutar(otroSolicitante, "MOSTRAR_TICKET[" + ticketId + "]").getError()
                .startsWith(SIN_PERMISO));
        assertTrue(ejecutar(director, "MOSTRAR_TICKET[2000000000]").getError()
                .startsWith("No se encontró el ticket con id 2000000000."));
    }

    @Test
    void unTicketReasignadoDejaDeVerseEnLaBandejaDelTecnicoAnterior() {
        Long otroTecnicoId = usuarios.buscarPorCorreo(otroTecnico).orElseThrow().getId();

        ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + otroTecnicoId + "]");

        assertEquals(List.of(), asuntos(ejecutar(tecnico, "LISTAR_TICKET[*]")));
        assertEquals(List.of(asuntoDelTicket), asuntos(ejecutar(otroTecnico, "LISTAR_TICKET[*]")));
        assertTrue(ejecutar(tecnico, "MOSTRAR_TICKET[" + ticketId + "]").getError().startsWith(SIN_PERMISO));
        assertEquals(2, ejecutar(director, "MOSTRAR_TICKET[" + ticketId + "]").getCamposResumen().keySet().stream()
                .filter(clave -> clave.startsWith("Asignación")).count());
    }

    @Test
    void auditoriaDeConversacionesSoloParaElDirector() {
        Faq faq = crearFaq();
        asignarFaq(conversacionId, faq);

        RespuestaDTO listado = ejecutar(director, "LISTAR_CONVERSACION[*]");
        String[] fila = Arrays.stream(listado.getDatos()).filter(f -> f[1].equals(solicitante)).findFirst()
                .orElseThrow();

        assertNull(listado.getError());
        assertEquals("escalada", fila[2]);
        assertEquals(faq.getPregunta(), fila[3]);
        assertEquals(String.valueOf(ticketId), fila[4]);
        assertTrue(contieneCorreo(ejecutar(director, "LISTAR_CONVERSACION[\"escalada\"]"), solicitante));
        assertFalse(contieneCorreo(ejecutar(director, "LISTAR_CONVERSACION[\"resuelta\"]"), solicitante));
        assertTrue(contieneCorreo(ejecutar(director, "LISTAR_CONVERSACION[, " + faq.getId() + "]"), solicitante));
        assertTrue(ejecutar(director, "LISTAR_CONVERSACION[, 2000000000]").getError()
                .startsWith("No se encontró la FAQ con id 2000000000."));
        assertTrue(ejecutar(tecnico, "LISTAR_CONVERSACION[*]").getError()
                .startsWith("No tienes permiso para ejecutar este comando."));
        assertTrue(ejecutar(director, "LISTAR_CONVERSACION[\"rara\"]").getError()
                .startsWith("El estado 'rara' no es válido. Estados válidos: abierta, resuelta, escalada."));
    }

    @Test
    void mostrarConversacionIncluyeMensajesFaqYTicket() {
        Faq faq = crearFaq();
        asignarFaq(conversacionId, faq);

        RespuestaDTO detalle = ejecutar(director, "MOSTRAR_CONVERSACION[" + conversacionId + "]");

        assertNull(detalle.getError());
        assertEquals(solicitante, detalle.getCamposResumen().get("Correo remitente"));
        assertEquals(faq.getPregunta(), detalle.getCamposResumen().get("FAQ usada"));
        assertEquals(String.valueOf(ticketId), detalle.getCamposResumen().get("Ticket"));
        assertEquals("Hola, buen dia", detalle.getDatos()[1][2]);
        assertTrue(ejecutar(director, "MOSTRAR_CONVERSACION[2000000000]").getError()
                .startsWith("No se encontró la conversación 2000000000."));
        assertTrue(ejecutar(solicitante, "MOSTRAR_CONVERSACION[" + conversacionId + "]").getError()
                .startsWith("No tienes permiso para ejecutar este comando."));
    }

    private static boolean contieneCorreo(RespuestaDTO respuesta, String correo) {
        return Arrays.stream(respuesta.getDatos()).anyMatch(fila -> fila[1].equals(correo));
    }

    private static List<String> asuntos(RespuestaDTO respuesta) {
        assertNull(respuesta.getError());
        return Arrays.stream(respuesta.getDatos()).skip(1).map(fila -> fila[1])
                .filter(asunto -> asunto.startsWith(MARCA)).toList();
    }

    private Long crearTicket(Long conversacion, String asunto, String remitente) {
        RespuestaDTO creado = ejecutar(remitente, "CREAR_TICKET[" + conversacion + ", \"" + asunto + "\", \"Detalle\"]");
        return Long.valueOf(creado.getDatos()[1][0]);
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

    private Faq crearFaq() {
        Faq faq = new Faq();
        faq.setPregunta(MARCA + UUID.randomUUID());
        faq.setRespuesta("r");
        faq.setActivo(true);
        return faqs.crear(faq);
    }

    private void asignarFaq(Long conversacion, Faq faq) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            gestor.getTransaction().begin();
            gestor.createQuery("UPDATE Conversacion c SET c.faq = :faq WHERE c.id = :id")
                    .setParameter("faq", faq).setParameter("id", conversacion).executeUpdate();
            gestor.getTransaction().commit();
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
