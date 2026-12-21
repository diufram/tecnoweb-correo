package com.tecnoweb.correo.modules.reporte;

import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.InteraccionBot;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.Ticket.Agrupacion;
import com.tecnoweb.correo.core.models.Ticket.ConteoPorEstado;
import com.tecnoweb.correo.core.models.Ticket.FilaCierre;
import com.tecnoweb.correo.core.models.Ticket.FiltroCierre;
import com.tecnoweb.correo.core.models.Ticket.FiltroMetricas;
import com.tecnoweb.correo.core.models.Usuario;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Solo consulta: cuenta y clasifica los tickets y las conversaciones del bot, sin escribir nada. */
public class ReporteServicio {
    private static final String SIN_ASIGNAR = "Sin asignar";
    private static final String SIN_MOTIVO = "sin motivo";
    private static final String MARCA_DE_MOTIVO = "Motivo: ";

    /** Una fila de un reporte de tickets por estado. */
    public record Grupo(String nombre, Map<String, Long> porEstado) {
    }

    public record Bot(long conversaciones, long resueltas, long escaladas, long enCurso, long respuestas) {
    }

    /** {@code motivo} es nulo en un cierre correcto y {@code cumpleSla} si no hay fecha de resolución. */
    public record Cierre(FilaCierre ticket, String motivo, Boolean cumpleSla) {
    }

    /** {@code cumplimientoSla} es el porcentaje de los cerrados correctamente; nulo si no hay ninguno. */
    public record Cierres(long correctos, long manuales, Map<String, Long> porMotivo, long pendientes,
            Double cumplimientoSla, Pagina<Cierre> listado) {
    }

    // ---------------------------------------------------------------- tickets por estado

    public List<Grupo> porUsuario(Agrupacion agrupacion, FiltroMetricas filtro, List<String> cis) {
        verificarFiltro(filtro.categoriaId(), filtro.prioridadCodigo());
        if (cis != null) {
            cis.forEach(this::usuario);
        }
        Map<Object, Map<String, Long>> conteos = contar(agrupacion, filtro, cis);
        List<Grupo> grupos = new ArrayList<>();
        conteos.forEach((ci, porEstado) -> {
            if (ci != null) {
                grupos.add(new Grupo(etiqueta(usuario((String) ci)), porEstado));
            }
        });
        grupos.sort(Comparator.comparing(Grupo::nombre, String.CASE_INSENSITIVE_ORDER));
        if (conteos.containsKey(null)) {
            grupos.add(new Grupo(SIN_ASIGNAR, conteos.get(null)));
        }
        return grupos;
    }

    public List<Grupo> porCategoria(FiltroMetricas filtro, List<Long> ids) {
        verificarFiltro(filtro.categoriaId(), filtro.prioridadCodigo());
        if (ids != null) {
            ids.forEach(this::categoria);
        }
        Map<Object, Map<String, Long>> conteos = contar(Agrupacion.CATEGORIA, filtro, ids);
        return Categoria.listar().stream()
                .filter(c -> conteos.containsKey(c.getId()))
                .map(c -> new Grupo(c.getNombre(), conteos.get(c.getId())))
                .toList();
    }

    public List<Grupo> porPrioridad(FiltroMetricas filtro, List<String> codigos) {
        verificarFiltro(filtro.categoriaId(), filtro.prioridadCodigo());
        if (codigos != null) {
            codigos.forEach(this::prioridad);
        }
        Map<Object, Map<String, Long>> conteos = contar(Agrupacion.PRIORIDAD, filtro, codigos);
        return Prioridad.listarPorPeso(null).stream()
                .filter(p -> conteos.containsKey(p.getCodigo()))
                .map(p -> new Grupo(p.getNombre(), conteos.get(p.getCodigo())))
                .toList();
    }

    /** Clave del grupo → estado → cantidad. Los grupos pedidos aparecen aunque no tengan tickets. */
    private Map<Object, Map<String, Long>> contar(Agrupacion agrupacion, FiltroMetricas filtro, List<?> claves) {
        Map<Object, Map<String, Long>> conteos = new HashMap<>();
        if (claves != null) {
            claves.forEach(clave -> conteos.put(clave, new HashMap<>()));
        }
        for (ConteoPorEstado conteo : Ticket.contarPorEstado(agrupacion, filtro, claves)) {
            conteos.computeIfAbsent(conteo.clave(), k -> new HashMap<>()).put(conteo.estado(), conteo.cantidad());
        }
        return conteos;
    }

    // ---------------------------------------------------------------- bot

    public Bot bot(LocalDate desde, LocalDate hasta) {
        Map<String, Long> porEstado = InteraccionBot.contarPorEstado(desde, hasta);
        long resueltas = porEstado.getOrDefault("RESUELTO", 0L);
        long escaladas = porEstado.getOrDefault("ESCALADO", 0L);
        long enCurso = porEstado.getOrDefault("NO_RESUELTO", 0L);
        return new Bot(resueltas + escaladas + enCurso, resueltas, escaladas, enCurso,
                InteraccionBot.contarRespuestasDelBot(desde, hasta));
    }

    // ---------------------------------------------------------------- cierres

    /** {@code correcto} limita solo el listado (nulo: ambos tipos); el resumen siempre cuenta los dos. */
    public Cierres cierres(FiltroCierre filtro, Boolean correcto, Paginacion paginacion) {
        verificarFiltro(filtro.categoriaId(), filtro.prioridadCodigo());
        if (filtro.tecnicoCi() != null) {
            usuario(filtro.tecnicoCi());
        }
        List<Cierre> todos = Ticket.listarCierres(filtro).stream()
                .map(f -> new Cierre(f, f.automatico() ? null : motivoDe(f.mensajeDeCierre()), cumpleSla(f)))
                .toList();
        List<Cierre> correctos = todos.stream().filter(c -> c.ticket().automatico()).toList();
        List<Cierre> manuales = todos.stream().filter(c -> !c.ticket().automatico()).toList();

        Map<String, Long> porMotivo = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        manuales.forEach(c -> porMotivo.merge(c.motivo(), 1L, Long::sum));

        long medidos = correctos.stream().filter(c -> c.cumpleSla() != null).count();
        Double cumplimiento = medidos == 0 ? null
                : 100.0 * correctos.stream().filter(c -> Boolean.TRUE.equals(c.cumpleSla())).count() / medidos;

        List<Cierre> elegidos = correcto == null ? todos : correcto ? correctos : manuales;
        List<Cierre> pagina = elegidos.stream().skip(paginacion.desplazamiento()).limit(paginacion.limite()).toList();
        return new Cierres(correctos.size(), manuales.size(), porMotivo, Ticket.contarPendientesDeCierre(filtro),
                cumplimiento, new Pagina<>(pagina, elegidos.size(), paginacion.pagina(), paginacion.limite()));
    }

    /** El motivo es el texto libre de DELETE_TICKET; cerrar con UPDATE_TICKET no lo pide. */
    private String motivoDe(String mensajeDeCierre) {
        int inicio = mensajeDeCierre == null ? -1 : mensajeDeCierre.indexOf(MARCA_DE_MOTIVO);
        return inicio < 0 ? SIN_MOTIVO
                : mensajeDeCierre.substring(inicio + MARCA_DE_MOTIVO.length()).trim().toLowerCase(Locale.ROOT);
    }

    /** El mismo MTTR de CU7: (resuelto − asignación) − pausa, comparado con el SLA de la prioridad. */
    private Boolean cumpleSla(FilaCierre f) {
        if (f.fechaResuelto() == null) {
            return null;
        }
        double horas = Duration.between(f.fechaAsignacion(), f.fechaResuelto()).toMillis() / 3_600_000.0
                - f.pausaSegundos() / 3600.0;
        return Math.max(0, horas) <= f.slaHoras();
    }

    // ---------------------------------------------------------------- común

    /** El nombre de cada técnico del listado, sin repetir consultas. */
    public Map<String, String> nombresDeTecnicos(List<Cierre> cierres) {
        Map<String, String> nombres = new LinkedHashMap<>();
        cierres.stream().map(c -> c.ticket().tecnicoCi()).filter(ci -> ci != null)
                .forEach(ci -> nombres.computeIfAbsent(ci, k -> nombreDe(usuario(k))));
        return nombres;
    }

    private void verificarFiltro(Long categoriaId, String prioridadCodigo) {
        if (categoriaId != null) {
            categoria(categoriaId);
        }
        if (prioridadCodigo != null) {
            prioridad(prioridadCodigo);
        }
    }

    private Usuario usuario(String ci) {
        return Usuario.buscarPorCi(ci).orElseThrow(() -> new ErrorNoEncontrado("No existe el usuario con CI " + ci + "."));
    }

    private void categoria(Long id) {
        Categoria.buscarPorId(id).orElseThrow(() -> new ErrorNoEncontrado("No existe la categoría con id " + id + "."));
    }

    private void prioridad(String codigo) {
        Prioridad.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe la prioridad " + codigo + "."));
    }

    private String nombreDe(Usuario usuario) {
        return (usuario.getNombre() + " " + (usuario.getApellido() == null ? "" : usuario.getApellido())).trim();
    }

    private String etiqueta(Usuario usuario) {
        return nombreDe(usuario) + " (CI " + usuario.getCi() + ")";
    }
}
