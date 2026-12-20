package com.tecnoweb.correo.core.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EsquemaDeLaBaseDeDatosTest {
    private static final Path CARPETA_DE_MIGRACIONES = Path.of("src/main/resources/db/migration");

    private static final Set<String> TABLAS_DEL_DICCIONARIO = Set.of("rol", "usuario", "categoria", "prioridad",
            "usuario_categoria", "usuario_prioridad", "faq", "interaccion_bot", "interaccion_mensaje", "ticket",
            "ticket_categoria", "ticket_historial", "ticket_mensaje", "ticket_adjuntos", "notificacion",
            "notificacion_destinatario", "asignacion", "usuario_asignacion");

    private static List<Path> archivosDeMigracion;
    private static String ddl;
    private static String ddlEnUnaLinea;

    @BeforeAll
    static void leerLasMigraciones() throws IOException {
        try (var archivos = Files.list(CARPETA_DE_MIGRACIONES)) {
            archivosDeMigracion = archivos.sorted(Comparator.comparingInt(EsquemaDeLaBaseDeDatosTest::versionDe)).toList();
        }
        ddl = archivosDeMigracion.stream().map(EsquemaDeLaBaseDeDatosTest::leer)
                .collect(Collectors.joining("\n")).toLowerCase(Locale.ROOT);
        ddlEnUnaLinea = ddl.replaceAll("\\(\\s+", "(").replaceAll("\\s+\\)", ")").replaceAll("\\s+", " ");
    }

    private static int versionDe(Path archivo) {
        return Integer.parseInt(archivo.getFileName().toString().replaceAll("^V(\\d+)__.*", "$1"));
    }

    @Test
    void hayUnArchivoDeMigracionPorCadaTablaDelDiccionario() {
        Set<String> creadas = ddl.lines()
                .filter(linea -> linea.startsWith("create table "))
                .map(linea -> linea.split("\\s+")[2])
                .collect(Collectors.toSet());

        assertEquals(TABLAS_DEL_DICCIONARIO, creadas);
        assertEquals(TABLAS_DEL_DICCIONARIO.size(), archivosDeMigracion.size());
    }

    @Test
    void cadaArchivoCreaUnaSolaTablaYSuNombreLaIndica() {
        for (Path archivo : archivosDeMigracion) {
            String contenido = leer(archivo).toLowerCase(Locale.ROOT);
            String tabla = archivo.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("^v\\d+__crear_", "").replace(".sql", "");

            assertEquals(1, contenido.lines().filter(linea -> linea.startsWith("create table ")).count());
            assertTrue(contenido.startsWith("create table " + tabla + " ("));
        }
    }

    @Test
    void lasTablasReferenciadasSeCreanAntesQueLasQueApuntanAEllas() {
        Set<String> creadas = new java.util.HashSet<>();
        for (Path archivo : archivosDeMigracion) {
            String contenido = leer(archivo).toLowerCase(Locale.ROOT);
            contenido.lines().filter(linea -> linea.contains(" references "))
                    .map(linea -> linea.replaceAll(".* references (\\w+).*", "$1"))
                    .forEach(referenciada -> assertTrue(creadas.contains(referenciada),
                            archivo.getFileName() + " referencia " + referenciada + " antes de crearla"));
            creadas.add(contenido.lines().findFirst().orElseThrow().split("\\s+")[2]);
        }
    }

    private static String leer(Path archivo) {
        try {
            return Files.readString(archivo);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Test
    void lasTablasDeAsociacionTienenLlavePrimariaCompuesta() {
        assertTrue(ddlEnUnaLinea.contains("primary key (categoria_id, usuario_ci)"));
        assertTrue(ddlEnUnaLinea.contains("primary key (prioridad_codigo, usuario_ci)"));
        assertTrue(ddlEnUnaLinea.contains("primary key (categoria_id, ticket_codigo)"));
        assertTrue(ddlEnUnaLinea.contains("primary key (notificacion_id, usuario_ci)"));
        assertTrue(ddlEnUnaLinea.contains("primary key (asignacion_id, usuario_ci)"));
    }

    @Test
    void rolUsuarioPrioridadYTicketSeIdentificanPorSuLlaveDeNegocio() {
        assertTrue(ddlEnUnaLinea.contains("create table rol (codigo varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("create table usuario (ci varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("create table prioridad (codigo varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("create table ticket (codigo varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("primary key (codigo)"));
        assertTrue(ddlEnUnaLinea.contains("primary key (ci)"));
        assertFalse(ddlEnUnaLinea.contains("rol_id"));
        assertFalse(ddlEnUnaLinea.contains("usuario_id"));
        assertFalse(ddlEnUnaLinea.contains("interaccion_bot_id bigint not null unique"));
    }

    @Test
    void lasLlavesForaneasHaciaLasTablasConLlaveDeNegocioSonDeTexto() {
        assertTrue(ddlEnUnaLinea.contains("rol_codigo varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("solicitante_ci varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("tecnico_asignado_ci varchar(20),"));
        assertTrue(ddlEnUnaLinea.contains("prioridad_codigo varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("ticket_codigo varchar(20) not null"));
    }

    @Test
    void lasLlavesDeTextoDeLasTablasDeAsociacionConservanSuLargo() {
        assertFalse(ddlEnUnaLinea.contains("varchar(255) not null, primary key"));
        assertTrue(ddlEnUnaLinea.contains("usuario_ci varchar(20) not null"));
        assertTrue(ddlEnUnaLinea.contains("ticket_codigo varchar(20) not null, primary key (categoria_id, ticket_codigo)"));
    }

    @Test
    void soloLasTablasQueMuestranIdEnElDiagramaUsanIdentificadorAutoincremental() {
        long conId = ddl.lines()
                .filter(linea -> linea.trim().startsWith("id bigint generated by default as identity"))
                .count();

        assertEquals(9, conId);
    }

    @Test
    void incluyeLasRestriccionesUnicasDelDiccionario() {
        assertTrue(ddlEnUnaLinea.contains("correo varchar(150) not null unique"));
        assertTrue(ddlEnUnaLinea.contains("peso_nivel integer not null unique"));
        assertTrue(ddlEnUnaLinea.contains("nombre_almacenado varchar(255) not null unique"));
        assertTrue(ddlEnUnaLinea.contains("unique (interaccion_bot_id, orden)"));
    }

    @Test
    void incluyeLasRestriccionesCheckDelDiccionario() {
        assertTrue(ddlEnUnaLinea.contains("sla_horas_resolucion > 0"));
        assertTrue(ddlEnUnaLinea.contains("check (estado in ('no_resuelto','resuelto','escalado'))"));
        assertTrue(ddlEnUnaLinea.contains("check (orden >= 1 and origen in ('usuario','bot'))"));
        assertTrue(ddlEnUnaLinea.contains("estado in ('en_espera','cliente_esperando_respuesta','esperando_por_cliente','resuelto','cerrado')"));
        assertTrue(ddlEnUnaLinea.contains("tipo_emisor = 'soporte' and canal_origen = 'web'"));
        assertTrue(ddlEnUnaLinea.contains("rol_participacion in ('solicitante','tecnico_asignado','aprobador')"));
    }

    @Test
    void usaJsonbParaLosDatosDeLaNotificacionYTimestampConZonaParaLasFechas() {
        assertTrue(ddlEnUnaLinea.contains("datos jsonb,"));
        assertTrue(ddlEnUnaLinea.contains("fecha_creacion timestamp(6) with time zone not null"));
        assertFalse(ddlEnUnaLinea.contains("timestamp(6),"));
        assertFalse(ddlEnUnaLinea.contains("timestamp(6) not null"));
    }

    @Test
    void elHistorialDelTicketTieneFechaDeActualizacionComoElDiagrama() {
        String historial = ddlEnUnaLinea.substring(ddlEnUnaLinea.indexOf("create table ticket_historial"));
        historial = historial.substring(0, historial.indexOf(";"));

        assertTrue(historial.contains("fecha_actualizacion"));
        assertTrue(historial.contains("tipo_evento"));
    }
}
