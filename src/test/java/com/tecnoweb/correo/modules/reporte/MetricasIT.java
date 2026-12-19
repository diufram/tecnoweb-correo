package com.tecnoweb.correo.modules.reporte;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.tecnoweb.correo.modules.indicador.IndicadorServicio;
import com.tecnoweb.correo.modules.notificacion.NotificacionRepositorio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import com.tecnoweb.correo.modules.ticket.TicketServicio;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MetricasIT {
    private static final String DOMINIO = "@integracion.test";
    private static final String MARCA = "IT-";
    private static final String MARZO = "\"2020-03-01\", \"2020-03-31\"";
    private static final String PERMISO = "No tienes permiso para ejecutar este comando.";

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
            new ConversacionServicio(conversaciones, tickets, faqs),
            new IndicadorServicio(tickets, conversaciones),
            new ReporteServicio(tickets, asignaciones, conversaciones));

    private String director;
    private String tecnico;
    private String solicitante;
    private Long tecnicoId;
    private Categoria categoria;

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
    void prepararTicketsDeMarzoDe2020() {
        director = crearUsuario(RolSistema.DIRECTOR);
        tecnico = crearUsuario(RolSistema.TECNICO);
        solicitante = crearUsuario(RolSistema.DOCENTE);
        tecnicoId = usuarios.buscarPorCorreo(tecnico).orElseThrow().getId();
        categoria = crearCategoria();

        Long resuelto = crearTicketAsignadoConRespuesta();
        ejecutar(tecnico, "CLASIFICAR_TICKET[" + resuelto + ", " + categoria.getId() + "]");
        ejecutar(tecnico, "RESOLVER_TICKET[" + resuelto + "]");
        fijarFechas(resuelto, LocalDateTime.of(2020, 3, 10, 10, 0), LocalDateTime.of(2020, 3, 10, 10, 45),
                LocalDateTime.of(2020, 3, 11, 14, 20));

        Long pendiente = crearTicketAsignadoConRespuesta();
        fijarFechas(pendiente, LocalDateTime.of(2020, 3, 12, 9, 0), LocalDateTime.of(2020, 3, 12, 12, 20), null);

        Long nuevo = crearTicket();
        fijarFechas(nuevo, LocalDateTime.of(2020, 3, 15, 8, 0), null, null);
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
    void frtMideDesdeLaCreacionHastaLaPrimeraRespuestaDelTecnico() {
        RespuestaDTO respuesta = ejecutar(director, "CALCULAR_FRT[" + MARZO + "]");

        assertNull(respuesta.getError());
        assertEquals("Métricas FRT (First Response Time)", respuesta.getTitulo());
        assertArrayEquals(new String[] {"Tickets en el período", "3"}, respuesta.getDatos()[1]);
        assertArrayEquals(new String[] {"Con primera respuesta", "2"}, respuesta.getDatos()[2]);
        assertArrayEquals(new String[] {"Sin respuesta", "1"}, respuesta.getDatos()[3]);
        assertArrayEquals(new String[] {"FRT promedio", "2 h 2 min"}, respuesta.getDatos()[4]);
        assertArrayEquals(new String[] {"FRT mediana", "2 h 2 min"}, respuesta.getDatos()[5]);
        assertArrayEquals(new String[] {"Respuesta más rápida", "45 min"}, respuesta.getDatos()[6]);
        assertArrayEquals(new String[] {"Respuesta más lenta", "3 h 20 min"}, respuesta.getDatos()[7]);
    }

    @Test
    void mttrMideDesdeLaCreacionHastaLaResolucion() {
        RespuestaDTO respuesta = ejecutar(tecnico, "CALCULAR_MTTR[" + MARZO + "]");

        assertNull(respuesta.getError());
        assertEquals("Métricas MTTR (Mean Time To Resolution)", respuesta.getTitulo());
        assertArrayEquals(new String[] {"Tickets en el período", "3"}, respuesta.getDatos()[1]);
        assertArrayEquals(new String[] {"Resueltos", "1"}, respuesta.getDatos()[2]);
        assertArrayEquals(new String[] {"Sin resolver", "2"}, respuesta.getDatos()[3]);
        assertArrayEquals(new String[] {"MTTR promedio", "1 d 4 h 20 min"}, respuesta.getDatos()[4]);
        assertArrayEquals(new String[] {"Resolución más lenta", "1 d 4 h 20 min"}, respuesta.getDatos()[7]);
    }

    @Test
    void unPeriodoSinTicketsDevuelveNoDisponibleYLosErroresSeRechazan() {
        RespuestaDTO vacio = ejecutar(director, "CALCULAR_FRT[\"2020-05-01\", \"2020-05-31\"]");

        assertArrayEquals(new String[] {"Tickets en el período", "0"}, vacio.getDatos()[1]);
        assertArrayEquals(new String[] {"FRT promedio", "N/D"}, vacio.getDatos()[4]);
        assertTrue(ejecutar(director, "CALCULAR_MTTR[\"2020-03-31\", \"2020-03-01\"]").getError()
                .startsWith("El campo 'desde' no puede ser posterior a 'hasta'."));
        assertTrue(ejecutar(director, "CALCULAR_FRT[\"31/03/2020\"]").getError()
                .startsWith("El campo 'desde' debe ser una fecha válida con formato yyyy-MM-dd."));
        assertTrue(ejecutar(solicitante, "CALCULAR_FRT[*]").getError().startsWith(PERMISO));
        assertTrue(ejecutar(solicitante, "CALCULAR_MTTR[*]").getError().startsWith(PERMISO));
    }

    @Test
    void reporteDeTicketsAgrupaPorEstadoCategoriaYTecnico() {
        RespuestaDTO porEstado = ejecutar(director, "REPORTE_TICKET[\"estado\", " + MARZO + "]");
        RespuestaDTO porCategoria = ejecutar(tecnico, "REPORTE_TICKET[\"categoria\", " + MARZO + "]");
        RespuestaDTO porTecnico = ejecutar(director, "REPORTE_TICKET[\"tecnico\", " + MARZO + "]");

        assertEquals("Tickets por estado", porEstado.getTitulo());
        assertArrayEquals(new String[][] {
            {"Grupo", "Tickets", "Resueltos", "Porcentaje"},
            {"nuevo", "1", "0", "33.3 %"},
            {"pendiente", "1", "0", "33.3 %"},
            {"resuelto", "1", "1", "33.3 %"},
            {"Total", "3", "1", "100.0 %"}}, porEstado.getDatos());
        assertArrayEquals(new String[][] {
            {"Grupo", "Tickets", "Resueltos", "Porcentaje"},
            {"Sin categoría", "2", "0", "66.7 %"},
            {categoria.getNombre(), "1", "1", "33.3 %"},
            {"Total", "3", "1", "100.0 %"}}, porCategoria.getDatos());
        assertArrayEquals(new String[][] {
            {"Grupo", "Tickets", "Resueltos", "Porcentaje"},
            {"Prueba Integracion", "2", "1", "66.7 %"},
            {"Sin asignar", "1", "0", "33.3 %"},
            {"Total", "3", "1", "100.0 %"}}, porTecnico.getDatos());
    }

    @Test
    void reporteDeTicketsRechazaCriteriosInvalidosYSinTicketsSoloMuestraElTotal() {
        assertEquals("El valor de 'agrupar' no es válido. Valores válidos: estado, categoria, tecnico.",
                ejecutar(director, "REPORTE_TICKET[\"prioridad\"]").getError());
        assertArrayEquals(new String[][] {
            {"Grupo", "Tickets", "Resueltos", "Porcentaje"},
            {"Total", "0", "0", "0.0 %"}},
                ejecutar(director, "REPORTE_TICKET[, \"2020-05-01\", \"2020-05-31\"]").getDatos());
        assertTrue(ejecutar(solicitante, "REPORTE_TICKET[*]").getError().startsWith(PERMISO));
    }

    @Test
    void reporteDelBotCuentaConversacionesTasasYFaqMasUsadas() {
        Faq masUsada = crearFaq();
        Faq otra = crearFaq();
        crearConversacionDeAbril("resuelta", masUsada);
        crearConversacionDeAbril("resuelta", masUsada);
        crearConversacionDeAbril("escalada", masUsada);
        crearConversacionDeAbril("abierta", otra);

        RespuestaDTO respuesta = ejecutar(tecnico, "REPORTE_BOT[\"2020-04-01\", \"2020-04-30\"]");

        assertNull(respuesta.getError());
        assertEquals("Estadísticas del bot", respuesta.getTitulo());
        assertArrayEquals(new String[][] {
            {"Indicador", "Valor"},
            {"Conversaciones en el período", "4"},
            {"Resueltas por el bot", "2"},
            {"Escaladas a ticket", "1"},
            {"Abiertas", "1"},
            {"Tasa de resolución del bot", "50.0 %"},
            {"Tasa de escalamiento", "25.0 %"}}, respuesta.getDatos());
        assertEquals("FAQ más usadas", respuesta.getSubtituloSeccion());
        assertEquals(List.of(masUsada.getPregunta(), otra.getPregunta()),
                List.copyOf(respuesta.getCamposResumen().keySet()));
        assertEquals("3 conversaciones", respuesta.getCamposResumen().get(masUsada.getPregunta()));
        assertEquals("N/D", ejecutar(director, "REPORTE_BOT[\"2020-06-01\", \"2020-06-30\"]").getDatos()[5][1]);
        assertTrue(ejecutar(solicitante, "REPORTE_BOT[*]").getError().startsWith(PERMISO));
    }

    private Long crearTicketAsignadoConRespuesta() {
        Long ticketId = crearTicket();
        ejecutar(director, "ASIGNAR_TICKET[" + ticketId + ", " + tecnicoId + "]");
        ejecutar(tecnico, "RESPONDER_TICKET[" + ticketId + ", \"Hola, buen dia\"]");
        return ticketId;
    }

    private Long crearTicket() {
        Long conversacionId = crearConversacion(solicitante, "abierta", null, null);
        RespuestaDTO creado = ejecutar(solicitante, "CREAR_TICKET[" + conversacionId + ", \"Asunto\", \"Detalle\"]");
        return Long.valueOf(creado.getDatos()[1][0]);
    }

    private void fijarFechas(Long ticketId, LocalDateTime creacion, LocalDateTime respuesta, LocalDateTime resuelto) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            gestor.getTransaction().begin();
            gestor.createNativeQuery("UPDATE ticket SET fecha_creacion = :creacion, fecha_resuelto = :resuelto "
                            + "WHERE id = :id")
                    .setParameter("creacion", creacion).setParameter("resuelto", resuelto)
                    .setParameter("id", ticketId).executeUpdate();
            if (respuesta != null) {
                gestor.createNativeQuery("UPDATE mensaje SET fecha_creacion = :respuesta WHERE emisor = 'tecnico' "
                                + "AND conversacion_id = (SELECT conversacion_id FROM ticket WHERE id = :id)")
                        .setParameter("respuesta", respuesta).setParameter("id", ticketId).executeUpdate();
            }
            gestor.getTransaction().commit();
        } finally {
            gestor.close();
        }
    }

    private Long crearConversacion(String correoRemitente, String estado, Faq faq, LocalDateTime creacion) {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            Conversacion conversacion = new Conversacion();
            conversacion.setCorreoRemitente(correoRemitente);
            conversacion.setEstado(estado);
            conversacion.setFaq(faq);
            gestor.getTransaction().begin();
            gestor.persist(conversacion);
            if (creacion != null) {
                gestor.flush();
                gestor.createNativeQuery("UPDATE conversacion SET fecha_creacion = :creacion WHERE id = :id")
                        .setParameter("creacion", creacion).setParameter("id", conversacion.getId()).executeUpdate();
            }
            gestor.getTransaction().commit();
            return conversacion.getId();
        } finally {
            gestor.close();
        }
    }

    private void crearConversacionDeAbril(String estado, Faq faq) {
        crearConversacion(solicitante, estado, faq, LocalDateTime.of(2020, 4, 10, 10, 0));
    }

    private Faq crearFaq() {
        Faq faq = new Faq();
        faq.setPregunta(MARCA + UUID.randomUUID());
        faq.setRespuesta("r");
        faq.setActivo(true);
        return faqs.crear(faq);
    }

    private Categoria crearCategoria() {
        Categoria nueva = new Categoria();
        nueva.setNombre(MARCA + UUID.randomUUID());
        nueva.setActivo(true);
        return categorias.crear(nueva);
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
