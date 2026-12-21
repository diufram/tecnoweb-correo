package com.tecnoweb.correo.modules.reporte;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket.Agrupacion;
import com.tecnoweb.correo.core.models.Ticket.FiltroCierre;
import com.tecnoweb.correo.core.models.Ticket.FiltroMetricas;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReporteControlador {
    private static final int DIAS_POR_DEFECTO = 30;
    private static final int ASUNTO_EN_TABLA = 60;
    private static final String SIN_DATOS = "sin datos";
    private static final List<String> ESTADOS = List.of("EN_ESPERA", "CLIENTE_ESPERANDO_RESPUESTA",
            "ESPERANDO_POR_CLIENTE", "RESUELTO", "CERRADO");
    private static final String[] FILTROS = {"desde", "hasta", "categoria_id", "prioridad_codigo"};

    private final ReporteServicio servicio;

    public ReporteControlador(ReporteServicio servicio) {
        this.servicio = servicio;
    }

    // ---------------------------------------------------------------- tickets por estado

    public Respuesta listarPorUsuario(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("tipo_usuario", "usuario_cis"));
        Validador v = new Validador(comando::valor);
        String tipo = v.campo("tipo_usuario").texto()
                .patron("^(ASIGNADO|SOLICITANTE)$", "debe ser ASIGNADO o SOLICITANTE").valor();
        List<String> cis = v.campo("usuario_cis").listaDeTextos().valor();
        v.verificar();
        FiltroMetricas filtro = leerFiltro(comando);
        boolean solicitante = "SOLICITANTE".equals(tipo);
        List<ReporteServicio.Grupo> grupos = servicio.porUsuario(
                solicitante ? Agrupacion.SOLICITANTE : Agrupacion.TECNICO, filtro, sinVacia(cis));
        return tablaPorEstado("Tickets por " + (solicitante ? "solicitante" : "usuario asignado") + ", "
                + periodo(filtro.desde(), filtro.hasta()), solicitante ? "Solicitante" : "Asignado a", grupos);
    }

    public Respuesta listarPorCategoria(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("categoria_ids"));
        Validador v = new Validador(comando::valor);
        List<Long> ids = v.campo("categoria_ids").listaDeNumeros().valor();
        v.verificar();
        FiltroMetricas filtro = leerFiltro(comando);
        String titulo = "Tickets por categoría, " + periodo(filtro.desde(), filtro.hasta());
        return new Respuesta.Compuesta(titulo, List.of(
                tablaPorEstado(titulo, "Categoría", servicio.porCategoria(filtro, sinVacia(ids))),
                new Respuesta.Mensaje("Nota", "Un ticket con varias categorías se cuenta en cada una, así que el "
                        + "total puede superar la cantidad de tickets.")));
    }

    public Respuesta listarPorPrioridad(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("prioridad_codigos"));
        Validador v = new Validador(comando::valor);
        List<String> codigos = v.campo("prioridad_codigos").listaDeTextos().valor();
        v.verificar();
        FiltroMetricas filtro = leerFiltro(comando);
        return tablaPorEstado("Tickets por prioridad, " + periodo(filtro.desde(), filtro.hasta()), "Prioridad",
                servicio.porPrioridad(filtro, sinVacia(codigos)));
    }

    /** Una columna por estado más el total, y una última fila que suma cada columna. */
    private Respuesta.Tabla tablaPorEstado(String titulo, String agrupacion, List<ReporteServicio.Grupo> grupos) {
        List<String> encabezados = new ArrayList<>();
        encabezados.add(agrupacion);
        encabezados.addAll(ESTADOS);
        encabezados.add("Total");
        List<List<String>> filas = new ArrayList<>();
        Map<String, Long> totales = new LinkedHashMap<>();
        for (ReporteServicio.Grupo grupo : grupos) {
            filas.add(fila(grupo.nombre(), grupo.porEstado()));
            grupo.porEstado().forEach((estado, cantidad) -> totales.merge(estado, cantidad, Long::sum));
        }
        filas.add(fila("Total", totales));
        return new Respuesta.Tabla(titulo, encabezados, filas);
    }

    private List<String> fila(String nombre, Map<String, Long> porEstado) {
        List<String> celdas = new ArrayList<>();
        celdas.add(nombre);
        long total = 0;
        for (String estado : ESTADOS) {
            long cantidad = porEstado.getOrDefault(estado, 0L);
            celdas.add(String.valueOf(cantidad));
            total += cantidad;
        }
        celdas.add(String.valueOf(total));
        return celdas;
    }

    // ---------------------------------------------------------------- bot

    public Respuesta verBot(Comando comando, String correoRemitente) {
        comando.verificarParametros("desde", "hasta");
        Periodo periodo = leerPeriodo(comando);
        ReporteServicio.Bot bot = servicio.bot(periodo.desde(), periodo.hasta());
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Periodo", periodo(periodo.desde(), periodo.hasta()));
        campos.put("Conversaciones", String.valueOf(bot.conversaciones()));
        campos.put("Resueltas por el bot", conPorcentaje(bot.resueltas(), bot.conversaciones()));
        campos.put("Escaladas a ticket", conPorcentaje(bot.escaladas(), bot.conversaciones()));
        campos.put("En curso", String.valueOf(bot.enCurso()));
        campos.put("Mensajes respondidos por el bot", String.valueOf(bot.respuestas()));
        return new Respuesta.Detalle("Conversaciones del bot", campos);
    }

    // ---------------------------------------------------------------- cierres

    public Respuesta listarCierres(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("tipo_cierre", "tecnico_ci", "pagina", "limite"));
        Validador v = new Validador(comando::valor);
        String tipo = v.campo("tipo_cierre").texto().patron("^(CORRECTO|MANUAL)$", "debe ser CORRECTO o MANUAL")
                .valor();
        String tecnico = v.campo("tecnico_ci").texto().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        FiltroMetricas filtro = leerFiltro(comando);
        ReporteServicio.Cierres cierres = servicio.cierres(new FiltroCierre(filtro.desde(), filtro.hasta(), tecnico,
                filtro.categoriaId(), filtro.prioridadCodigo()), tipo == null ? null : "CORRECTO".equals(tipo),
                paginacion);

        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Periodo", periodo(filtro.desde(), filtro.hasta()));
        resumen.put("Cerrados correctamente", String.valueOf(cierres.correctos()));
        resumen.put("Cerrados a mano", String.valueOf(cierres.manuales()));
        cierres.porMotivo().forEach((motivo, cantidad) -> resumen.put("A mano: " + motivo, String.valueOf(cantidad)));
        resumen.put("Resueltos pendientes de cierre (hoy)", String.valueOf(cierres.pendientes()));
        resumen.put("Cumplimiento de SLA de los cerrados correctamente", porcentaje(cierres.cumplimientoSla()));

        Map<String, String> tecnicos = servicio.nombresDeTecnicos(cierres.listado().registros());
        List<List<String>> filas = cierres.listado().registros().stream().map(c -> List.of(
                c.ticket().codigo(),
                recortar(c.ticket().asunto(), ASUNTO_EN_TABLA),
                c.ticket().tecnicoCi() == null ? "—" : tecnicos.get(c.ticket().tecnicoCi()),
                vacioSiNulo(c.ticket().categorias()),
                c.ticket().prioridadCodigo(),
                c.motivo() == null ? "CORRECTO" : "MANUAL: " + c.motivo(),
                fecha(c.ticket().fechaResuelto()),
                fecha(c.ticket().fechaCierre()),
                String.valueOf(c.ticket().reaperturas()),
                c.cumpleSla() == null ? SIN_DATOS : c.cumpleSla() ? "Cumplido" : "Incumplido")).toList();
        return new Respuesta.Compuesta("Reporte de cierres", List.of(
                new Respuesta.Detalle("Resumen de cierres", resumen),
                new Respuesta.Tabla(cierres.listado().titulo("Tickets cerrados"), List.of("Código", "Asunto",
                        "Técnico", "Categorías", "Prioridad", "Tipo de cierre", "Resuelto", "Cerrado", "Reaperturas",
                        "SLA"), filas)));
    }

    // ---------------------------------------------------------------- lectura y formato

    private record Periodo(LocalDate desde, LocalDate hasta) {
    }

    /** Sin fechas, los últimos 30 días. */
    private Periodo leerPeriodo(Comando comando) {
        Validador v = new Validador(comando::valor);
        LocalDate desde = v.campo("desde").fecha().valor();
        LocalDate hasta = v.campo("hasta").fecha().valor();
        v.verificar();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ErrorValidacion(Map.of("desde", "no puede ser posterior a 'hasta'"));
        }
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        return new Periodo(desde == null ? fin.minusDays(DIAS_POR_DEFECTO) : desde, fin);
    }

    private FiltroMetricas leerFiltro(Comando comando) {
        Periodo periodo = leerPeriodo(comando);
        Validador v = new Validador(comando::valor);
        Long categoriaId = v.campo("categoria_id").numero().minimo(1).valor();
        String prioridad = v.campo("prioridad_codigo").texto().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .valor();
        v.verificar();
        return new FiltroMetricas(periodo.desde(), periodo.hasta(), categoriaId, prioridad);
    }

    private String[] con(String... propios) {
        String[] todos = new String[propios.length + FILTROS.length];
        System.arraycopy(propios, 0, todos, 0, propios.length);
        System.arraycopy(FILTROS, 0, todos, propios.length, FILTROS.length);
        return todos;
    }

    /** Una lista vacía ({@code []}) equivale a no enviarla. */
    private <T> List<T> sinVacia(List<T> lista) {
        return lista == null || lista.isEmpty() ? null : lista;
    }

    private String periodo(LocalDate desde, LocalDate hasta) {
        return desde + " a " + hasta;
    }

    private String conPorcentaje(long parte, long total) {
        return total == 0 ? String.valueOf(parte) : parte + " (" + porcentaje(100.0 * parte / total) + ")";
    }

    private String porcentaje(Double valor) {
        return valor == null ? SIN_DATOS : String.format(Locale.ROOT, "%.1f %%", valor);
    }
}
