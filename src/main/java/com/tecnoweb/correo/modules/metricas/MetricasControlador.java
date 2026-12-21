package com.tecnoweb.correo.modules.metricas;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket.FiltroMetricas;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MetricasControlador {
    private static final int DIAS_POR_DEFECTO = 30;
    private static final String SIN_DATOS = "sin datos";
    private static final String ROLES = "^(TECNICO|DIRECTOR)$";
    private static final String[] FILTROS = {"desde", "hasta", "categoria_id", "prioridad_codigo"};

    private final MetricasServicio servicio;

    public MetricasControlador(MetricasServicio servicio) {
        this.servicio = servicio;
    }

    // ---------------------------------------------------------------- FRT

    public Respuesta verFrtDeUsuario(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("usuario_ci"));
        Medido medido = leerUsuario(comando, correoRemitente);
        MetricasServicio.Frt frt = servicio.frtDeUsuario(medido.usuario().getCi(), medido.filtro());
        Map<String, String> campos = cabecera(medido.usuario(), medido.filtro());
        camposFrt(campos, frt, "FRT del técnico (desde su asignación)");
        return new Respuesta.Detalle("FRT de " + nombreDe(medido.usuario()), campos);
    }

    public Respuesta listarFrtDeUsuarios(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("usuario_cis", "rol"));
        Ranking ranking = leerRanking(comando);
        List<List<String>> filas = servicio.rankingFrt(ranking.cis(), ranking.rol(), ranking.filtro()).stream()
                .map(m -> List.of(m.usuario().getCi(), nombreDe(m.usuario()), horas(m.indicador().horas()),
                        String.valueOf(m.indicador().respondidos()), String.valueOf(m.indicador().sinRespuesta())))
                .toList();
        return new Respuesta.Tabla("Ranking de FRT, " + periodo(ranking.filtro()),
                List.of("CI", "Usuario", "FRT (horas)", "Respondidos", "Sin primera respuesta"), filas);
    }

    public Respuesta verFrtGeneral(Comando comando, String correoRemitente) {
        comando.verificarParametros(FILTROS);
        FiltroMetricas filtro = leerFiltro(comando);
        Map<String, String> campos = cabecera(null, filtro);
        camposFrt(campos, servicio.frtGeneral(filtro), "FRT del ticket (desde su creación)");
        return new Respuesta.Detalle("FRT general", campos);
    }

    // ---------------------------------------------------------------- MTTR

    public Respuesta verMttrDeUsuario(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("usuario_ci"));
        Medido medido = leerUsuario(comando, correoRemitente);
        MetricasServicio.Mttr mttr = servicio.mttrDeUsuario(medido.usuario().getCi(), medido.filtro());
        Map<String, String> campos = cabecera(medido.usuario(), medido.filtro());
        camposMttr(campos, mttr);
        return new Respuesta.Detalle("MTTR de " + nombreDe(medido.usuario()), campos);
    }

    public Respuesta listarMttrDeUsuarios(Comando comando, String correoRemitente) {
        comando.verificarParametros(con("usuario_cis", "rol"));
        Ranking ranking = leerRanking(comando);
        List<List<String>> filas = servicio.rankingMttr(ranking.cis(), ranking.rol(), ranking.filtro()).stream()
                .map(m -> List.of(m.usuario().getCi(), nombreDe(m.usuario()), horas(m.indicador().horas()),
                        String.valueOf(m.indicador().resueltos()), horas(m.indicador().pausaHoras()),
                        porcentaje(m.indicador().cumplimientoSla())))
                .toList();
        return new Respuesta.Tabla("Ranking de MTTR, " + periodo(ranking.filtro()),
                List.of("CI", "Usuario", "MTTR (horas)", "Resueltos", "Pausa promedio (horas)", "Cumplimiento de SLA"),
                filas);
    }

    public Respuesta verMttrGeneral(Comando comando, String correoRemitente) {
        comando.verificarParametros(FILTROS);
        FiltroMetricas filtro = leerFiltro(comando);
        Map<String, String> campos = cabecera(null, filtro);
        camposMttr(campos, servicio.mttrGeneral(filtro));
        return new Respuesta.Detalle("MTTR general", campos);
    }

    // ---------------------------------------------------------------- lectura

    private record Medido(Usuario usuario, FiltroMetricas filtro) {
    }

    private record Ranking(List<String> cis, String rol, FiltroMetricas filtro) {
    }

    /** Sin {@code usuario_ci} se mide al remitente; un técnico solo puede medirse a sí mismo (E06). */
    private Medido leerUsuario(Comando comando, String correoRemitente) {
        Validador v = new Validador(comando::valor);
        String ci = v.campo("usuario_ci").texto().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX).valor();
        v.verificar();
        FiltroMetricas filtro = leerFiltro(comando);
        Usuario remitente = servicio.remitente(correoRemitente);
        if (ci == null || ci.equals(remitente.getCi())) {
            return new Medido(remitente, filtro);
        }
        if (RolSistema.TECNICO.getCodigo().equals(remitente.getRolCodigo())) {
            throw new ErrorPermiso();
        }
        return new Medido(servicio.usuario(ci), filtro);
    }

    private Ranking leerRanking(Comando comando) {
        Validador v = new Validador(comando::valor);
        List<String> cis = v.campo("usuario_cis").listaDeTextos().valor();
        String rol = v.campo("rol").texto().patron(ROLES, "debe ser TECNICO o DIRECTOR").valor();
        v.verificar();
        return new Ranking(cis, rol, leerFiltro(comando));
    }

    /** Los cuatro filtros son opcionales; sin fechas, los últimos 30 días. */
    private FiltroMetricas leerFiltro(Comando comando) {
        Validador v = new Validador(comando::valor);
        LocalDate desde = v.campo("desde").fecha().valor();
        LocalDate hasta = v.campo("hasta").fecha().valor();
        Long categoriaId = v.campo("categoria_id").numero().minimo(1).valor();
        String prioridad = v.campo("prioridad_codigo").texto().minCaracteres(1).maxCaracteres(Prioridad.CODIGO_MAX)
                .valor();
        v.verificar();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ErrorValidacion(Map.of("desde", "no puede ser posterior a 'hasta'"));
        }
        if (desde == null && hasta == null) {
            hasta = LocalDate.now();
            desde = hasta.minusDays(DIAS_POR_DEFECTO);
        } else if (desde == null) {
            desde = hasta.minusDays(DIAS_POR_DEFECTO);
        } else if (hasta == null) {
            hasta = LocalDate.now();
        }
        return new FiltroMetricas(desde, hasta, categoriaId, prioridad);
    }

    private String[] con(String... propios) {
        String[] todos = new String[propios.length + FILTROS.length];
        System.arraycopy(propios, 0, todos, 0, propios.length);
        System.arraycopy(FILTROS, 0, todos, propios.length, FILTROS.length);
        return todos;
    }

    // ---------------------------------------------------------------- formato

    private Map<String, String> cabecera(Usuario usuario, FiltroMetricas filtro) {
        Map<String, String> campos = new LinkedHashMap<>();
        if (usuario != null) {
            campos.put("Usuario", nombreDe(usuario) + " (CI " + usuario.getCi() + ")");
        }
        campos.put("Periodo", periodo(filtro));
        if (filtro.categoriaId() != null) {
            campos.put("Categoría", "id " + filtro.categoriaId());
        }
        if (filtro.prioridadCodigo() != null) {
            campos.put("Prioridad", filtro.prioridadCodigo());
        }
        return campos;
    }

    private void camposFrt(Map<String, String> campos, MetricasServicio.Frt frt, String etiqueta) {
        campos.put(etiqueta, horas(frt.horas()));
        campos.put("Tickets respondidos", String.valueOf(frt.respondidos()));
        campos.put("Tickets sin primera respuesta", String.valueOf(frt.sinRespuesta()));
    }

    private void camposMttr(Map<String, String> campos, MetricasServicio.Mttr mttr) {
        campos.put("MTTR", horas(mttr.horas()));
        campos.put("Tickets resueltos", String.valueOf(mttr.resueltos()));
        campos.put("Tiempo en pausa promedio", horas(mttr.pausaHoras()));
        campos.put("Cumplimiento de SLA", porcentaje(mttr.cumplimientoSla()));
    }

    private String periodo(FiltroMetricas filtro) {
        return filtro.desde() + " a " + filtro.hasta();
    }

    private String horas(Double horas) {
        return horas == null ? SIN_DATOS : String.format(Locale.ROOT, "%.1f h", horas);
    }

    private String porcentaje(Double valor) {
        return valor == null ? SIN_DATOS : String.format(Locale.ROOT, "%.1f %%", valor);
    }

    private String nombreDe(Usuario usuario) {
        return (usuario.getNombre() + " " + vacioSiNulo(usuario.getApellido())).trim();
    }
}
