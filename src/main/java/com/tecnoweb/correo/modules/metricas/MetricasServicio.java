package com.tecnoweb.correo.modules.metricas;

import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.Ticket.FilaMetricas;
import com.tecnoweb.correo.core.models.Ticket.FiltroMetricas;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Solo consulta: calcula FRT y MTTR con los datos que ya guardan los tickets, sin escribir nada. */
public class MetricasServicio {
    private static final Set<String> ESTADOS_ABIERTOS_NO = Set.of("RESUELTO", "CERRADO");

    /** {@code horas} es nulo cuando no hay datos: se muestra "sin datos" y no 0. */
    public record Frt(Double horas, long respondidos, long sinRespuesta) {
    }

    public record Mttr(Double horas, long resueltos, Double pausaHoras, Double cumplimientoSla) {
    }

    public record Medido<T>(Usuario usuario, T indicador) {
    }

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo).orElseThrow(ErrorPermiso::new);
    }

    // ---------------------------------------------------------------- FRT

    public Frt frtDeUsuario(String ci, FiltroMetricas filtro) {
        verificarMedible(ci);
        return frtPorAsignacion(Ticket.listarParaMetricas(filtro, ci));
    }

    public Frt frtGeneral(FiltroMetricas filtro) {
        List<FilaMetricas> filas = Ticket.listarParaMetricas(filtro, null);
        return resumenFrt(filas, promedio(filas, f -> f.fechaRespuesta() == null ? null
                : horas(f.fechaCreacion(), f.fechaRespuesta())));
    }

    public List<Medido<Frt>> rankingFrt(List<String> cis, String rol, FiltroMetricas filtro) {
        return ranking(cis, rol, filtro, this::frtPorAsignacion, Frt::horas);
    }

    /** Desde que el técnico recibió el ticket; si ya había respuesta antes (ticket reasignado) ese ticket no entra. */
    private Frt frtPorAsignacion(List<FilaMetricas> filas) {
        return resumenFrt(filas, promedio(filas, f -> {
            if (f.fechaRespuesta() == null || f.fechaRespuesta().isBefore(f.fechaAsignacion())) {
                return null;
            }
            return horas(f.fechaAsignacion(), f.fechaRespuesta());
        }));
    }

    private Frt resumenFrt(List<FilaMetricas> filas, Double promedio) {
        long respondidos = filas.stream().filter(f -> f.fechaRespuesta() != null).count();
        long sinRespuesta = filas.stream()
                .filter(f -> f.fechaRespuesta() == null && !ESTADOS_ABIERTOS_NO.contains(f.estado())).count();
        return new Frt(promedio, respondidos, sinRespuesta);
    }

    // ---------------------------------------------------------------- MTTR

    public Mttr mttrDeUsuario(String ci, FiltroMetricas filtro) {
        verificarMedible(ci);
        return mttrDe(Ticket.listarParaMetricas(filtro, ci));
    }

    public Mttr mttrGeneral(FiltroMetricas filtro) {
        return mttrDe(Ticket.listarParaMetricas(filtro, null));
    }

    public List<Medido<Mttr>> rankingMttr(List<String> cis, String rol, FiltroMetricas filtro) {
        return ranking(cis, rol, filtro, this::mttrDe, Mttr::horas);
    }

    private Mttr mttrDe(List<FilaMetricas> filas) {
        List<FilaMetricas> resueltos = filas.stream().filter(f -> f.fechaResuelto() != null).toList();
        if (resueltos.isEmpty()) {
            return new Mttr(null, 0, null, null);
        }
        Double mttr = promedio(resueltos, this::mttrDelTicket);
        Double pausa = promedio(resueltos, f -> f.pausaSegundos() / 3600.0);
        long cumplen = resueltos.stream().filter(f -> mttrDelTicket(f) <= f.slaHoras()).count();
        return new Mttr(mttr, resueltos.size(), pausa, 100.0 * cumplen / resueltos.size());
    }

    /** (resuelto − asignación) − pausa, sin bajar de cero. */
    private double mttrDelTicket(FilaMetricas f) {
        return Math.max(0, horas(f.fechaAsignacion(), f.fechaResuelto()) - f.pausaSegundos() / 3600.0);
    }

    // ---------------------------------------------------------------- común

    /** Los usuarios internos activos que entran en el ranking, del más rápido al más lento y los "sin datos" al final. */
    private <T> List<Medido<T>> ranking(List<String> cis, String rol, FiltroMetricas filtro,
            Function<List<FilaMetricas>, T> indicador, Function<T, Double> horas) {
        List<FilaMetricas> filas = Ticket.listarParaMetricas(filtro, null);
        List<Medido<T>> resultado = new ArrayList<>();
        for (Usuario usuario : usuariosInternos(cis, rol)) {
            List<FilaMetricas> suyas = filas.stream().filter(f -> usuario.getCi().equals(f.tecnicoCi())).toList();
            resultado.add(new Medido<>(usuario, indicador.apply(suyas)));
        }
        resultado.sort(Comparator.comparing((Medido<T> m) -> horas.apply(m.indicador()),
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(m -> m.usuario().getCi()));
        return resultado;
    }

    private List<Usuario> usuariosInternos(List<String> cis, String rol) {
        List<Usuario> internos = new ArrayList<>();
        for (RolSistema r : List.of(RolSistema.DIRECTOR, RolSistema.TECNICO)) {
            if (rol == null || r.name().equals(rol)) {
                internos.addAll(Usuario.listarActivosPorRol(r.getCodigo()));
            }
        }
        if (cis != null) {
            internos.removeIf(u -> !cis.contains(u.getCi()));
        }
        return internos;
    }

    /** Solo se mide a personal de plataforma que existe (E07). */
    private void verificarMedible(String ci) {
        Usuario usuario = Usuario.buscarPorCi(ci)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe el usuario con CI " + ci + "."));
        boolean interno = RolSistema.DIRECTOR.getCodigo().equals(usuario.getRolCodigo())
                || RolSistema.TECNICO.getCodigo().equals(usuario.getRolCodigo());
        if (!interno) {
            throw new ErrorNoEncontrado("El usuario con CI " + ci + " no es personal de plataforma: no se le miden "
                    + "indicadores.");
        }
    }

    public Usuario usuario(String ci) {
        return Usuario.buscarPorCi(ci).orElseThrow(() -> new ErrorNoEncontrado("No existe el usuario con CI " + ci + "."));
    }

    private static double horas(OffsetDateTime desde, OffsetDateTime hasta) {
        return Duration.between(desde, hasta).toMillis() / 3_600_000.0;
    }

    private static Double promedio(List<FilaMetricas> filas, Function<FilaMetricas, Double> valor) {
        return filas.stream().map(valor).filter(v -> v != null).mapToDouble(Double::doubleValue).average()
                .stream().boxed().findFirst().orElse(null);
    }
}
