package com.tecnoweb.correo.core.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EsquemaDeLaBaseDeDatosTest {
    private static final List<Class<?>> ENTIDADES = List.of(Rol.class, Usuario.class, Categoria.class,
            Prioridad.class, UsuarioCategoria.class, UsuarioPrioridad.class, Faq.class, InteraccionBot.class,
            InteraccionMensaje.class, Ticket.class, TicketCategoria.class, TicketHistorial.class,
            TicketMensaje.class, TicketAdjuntos.class, Notificacion.class, NotificacionDestinatario.class,
            Asignacion.class, UsuarioAsignacion.class);

    private static final Set<String> TABLAS_DEL_DICCIONARIO = Set.of("rol", "usuario", "categoria", "prioridad",
            "usuario_categoria", "usuario_prioridad", "faq", "interaccion_bot", "interaccion_mensaje", "ticket",
            "ticket_categoria", "ticket_historial", "ticket_mensaje", "ticket_adjuntos", "notificacion",
            "notificacion_destinatario", "asignacion", "usuario_asignacion");

    private static String ddl;

    @BeforeAll
    static void generarElEsquemaSinBaseDeDatos(@TempDir Path carpeta) throws IOException {
        Path archivo = carpeta.resolve("esquema.sql");
        Map<String, Object> propiedades = new HashMap<>();
        propiedades.put("jakarta.persistence.schema-generation.database.action", "none");
        propiedades.put("jakarta.persistence.schema-generation.scripts.action", "create");
        propiedades.put("jakarta.persistence.schema-generation.scripts.create-target", archivo.toString());
        propiedades.put("hibernate.hbm2ddl.auto", "none");
        propiedades.put("hibernate.connection.provider_class",
                "org.hibernate.engine.jdbc.connections.internal.DriverManagerConnectionProviderImpl");
        propiedades.put("hibernate.connection.initial_pool_size", "0");
        propiedades.put("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect");
        propiedades.put("hibernate.boot.allow_jdbc_metadata_access", "false");
        propiedades.put("jakarta.persistence.jdbc.url", "jdbc:postgresql://localhost:1/sin_base_de_datos");
        propiedades.put("jakarta.persistence.jdbc.user", "nadie");
        propiedades.put("jakarta.persistence.jdbc.password", "nada");
        Persistence.generateSchema("sanamedPU", propiedades);
        ddl = Files.readString(archivo).toLowerCase(Locale.ROOT);
    }

    @Test
    void creaExactamenteLasTablasDelDiccionarioDeDatos() {
        Set<String> creadas = ddl.lines()
                .filter(linea -> linea.startsWith("create table "))
                .map(linea -> linea.split("\\s+")[2].replace("public.", ""))
                .collect(Collectors.toSet());

        assertEquals(TABLAS_DEL_DICCIONARIO, creadas);
    }

    @Test
    void lasTablasDeAsociacionTienenLlavePrimariaCompuesta() {
        assertTrue(ddl.contains("primary key (categoria_id, usuario_ci)"));
        assertTrue(ddl.contains("primary key (prioridad_codigo, usuario_ci)"));
        assertTrue(ddl.contains("primary key (categoria_id, ticket_codigo)"));
        assertTrue(ddl.contains("primary key (notificacion_id, usuario_ci)"));
        assertTrue(ddl.contains("primary key (asignacion_id, usuario_ci)"));
    }

    @Test
    void rolUsuarioPrioridadYTicketSeIdentificanPorSuLlaveDeNegocio() {
        assertTrue(ddl.contains("create table rol (codigo varchar(20) not null"));
        assertTrue(ddl.contains("create table usuario (ci varchar(20) not null"));
        assertTrue(ddl.contains("create table prioridad (codigo varchar(20) not null"));
        assertTrue(ddl.contains("create table ticket (codigo varchar(20) not null"));
        assertTrue(ddl.contains("primary key (codigo)"));
        assertTrue(ddl.contains("primary key (ci)"));
        assertFalse(ddl.contains("rol_id"));
        assertFalse(ddl.contains("usuario_id"));
        assertFalse(ddl.contains("interaccion_bot_id bigint not null unique"));
    }

    @Test
    void lasLlavesForaneasHaciaLasTablasConLlaveDeNegocioSonDeTexto() {
        assertTrue(ddl.contains("rol_codigo varchar(20) not null"));
        assertTrue(ddl.contains("solicitante_ci varchar(20) not null"));
        assertTrue(ddl.contains("tecnico_asignado_ci varchar(20),"));
        assertTrue(ddl.contains("prioridad_codigo varchar(20) not null"));
        assertTrue(ddl.contains("ticket_codigo varchar(20) not null"));
    }

    @Test
    void lasLlavesDeTextoDeLasTablasDeAsociacionConservanSuLargo() {
        assertFalse(ddl.contains("varchar(255) not null, primary key"));
        assertTrue(ddl.contains("usuario_ci varchar(20) not null"));
        assertTrue(ddl.contains("ticket_codigo varchar(20) not null, primary key (categoria_id, ticket_codigo)"));
    }

    @Test
    void soloLasTablasQueMuestranIdEnElDiagramaUsanIdentificadorAutoincremental() {
        long conId = ddl.lines()
                .filter(linea -> linea.startsWith("create table "))
                .filter(linea -> linea.contains("(id bigint generated by default as identity"))
                .count();

        assertEquals(9, conId);
    }

    @Test
    void incluyeLasRestriccionesUnicasDelDiccionario() {
        assertTrue(ddl.contains("correo varchar(150) not null unique"));
        assertTrue(ddl.contains("peso_nivel integer not null unique"));
        assertTrue(ddl.contains("nombre_almacenado varchar(255) not null unique"));
        assertTrue(ddl.contains("unique (interaccion_bot_id, orden)"));
    }

    @Test
    void incluyeLasRestriccionesCheckDelDiccionario() {
        assertTrue(ddl.contains("sla_horas_resolucion > 0"));
        assertTrue(ddl.contains("check (estado in ('no_resuelto','resuelto','escalado'))"));
        assertTrue(ddl.contains("check (orden >= 1 and origen in ('usuario','bot'))"));
        assertTrue(ddl.contains("estado in ('en_espera','cliente_esperando_respuesta','esperando_por_cliente','resuelto','cerrado')"));
        assertTrue(ddl.contains("tipo_emisor = 'soporte' and canal_origen = 'web'"));
        assertTrue(ddl.contains("rol_participacion in ('solicitante','tecnico_asignado','aprobador')"));
    }

    @Test
    void usaJsonbParaLosDatosDeLaNotificacionYTimestampConZonaParaLasFechas() {
        assertTrue(ddl.contains("datos jsonb,"));
        assertTrue(ddl.contains("fecha_creacion timestamp(6) with time zone not null"));
        assertFalse(ddl.contains("timestamp(6),"));
        assertFalse(ddl.contains("timestamp(6) not null"));
    }

    @Test
    void elHistorialDelTicketTieneFechaDeActualizacionComoElDiagrama() {
        String historial = ddl.substring(ddl.indexOf("create table ticket_historial"));
        historial = historial.substring(0, historial.indexOf(";"));

        assertTrue(historial.contains("fecha_actualizacion"));
        assertTrue(historial.contains("tipo_evento"));
    }

    @Test
    void laClaveCompuestaSeComparaPorSusValores() {
        UsuarioCategoria.Clave una = new UsuarioCategoria.Clave("1111111", 2L);
        UsuarioCategoria.Clave igual = new UsuarioCategoria.Clave("1111111", 2L);
        UsuarioCategoria.Clave otra = new UsuarioCategoria.Clave("1111111", 3L);

        assertEquals(una, igual);
        assertEquals(una.hashCode(), igual.hashCode());
        assertNotEquals(una, otra);
    }
}
