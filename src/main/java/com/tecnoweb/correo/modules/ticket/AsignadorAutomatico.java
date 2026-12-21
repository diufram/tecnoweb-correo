package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Elige quién atiende un ticket nuevo: entre los técnicos activos que tienen la prioridad y las categorías, el de
 * menor puntaje de FRT, MTTR y tickets abiertos; si ninguno coincide, el director activo más antiguo.
 */
class AsignadorAutomatico {
    private static final double PESO_FRT = 0.3;
    private static final double PESO_MTTR = 0.4;
    private static final double PESO_ABIERTOS = 0.3;

    record Eleccion(Usuario usuario, String detalle) {
    }

    private record Puntuado(Usuario.Cobertura cobertura, double puntaje, long abiertos) {
    }

    Eleccion elegir(Prioridad prioridad, List<Long> categoriaIds) {
        List<Usuario.Cobertura> candidatos = Usuario.candidatosParaTicket(
                RolSistema.TECNICO.getCodigo(), prioridad.getCodigo(), categoriaIds);
        if (candidatos.isEmpty()) {
            return directorDeRespaldo();
        }
        List<Usuario.Cobertura> mejorCobertura = losQueMasCubren(candidatos);
        if (mejorCobertura.size() == 1) {
            return new Eleccion(usuario(mejorCobertura.get(0)), "único técnico que cubre la prioridad y las categorías");
        }
        Puntuado ganador = puntuar(mejorCobertura, prioridad).stream()
                .min(Comparator.comparingDouble(Puntuado::puntaje)
                        .thenComparingLong(Puntuado::abiertos)
                        .thenComparing(puntuado -> puntuado.cobertura().ci()))
                .orElseThrow();
        return new Eleccion(usuario(ganador.cobertura()),
                String.format(Locale.ROOT, "puntaje %.2f", ganador.puntaje()));
    }

    private Eleccion directorDeRespaldo() {
        Usuario director = Usuario.primerActivoPorRol(RolSistema.DIRECTOR.getCodigo())
                .orElseThrow(() -> new ErrorAplicacion("No hay ningún técnico ni director activo que pueda atender el "
                        + "ticket. Avisa al administrador."));
        return new Eleccion(director, "director de respaldo");
    }

    /** Los que cubren todas las categorías; si no hay, los que cubren más de ellas. */
    private List<Usuario.Cobertura> losQueMasCubren(List<Usuario.Cobertura> candidatos) {
        int maximo = candidatos.stream().mapToInt(Usuario.Cobertura::categoriasCubiertas).max().orElse(0);
        return candidatos.stream().filter(candidato -> candidato.categoriasCubiertas() == maximo).toList();
    }

    private List<Puntuado> puntuar(List<Usuario.Cobertura> candidatos, Prioridad prioridad) {
        double frtEquipo = Ticket.promedioHorasHastaRespuesta(null).orElse(0.0);
        double mttrEquipo = Ticket.promedioHorasHastaResolucion(null).orElse(0.0);
        double sla = prioridad.getSlaHorasResolucion();
        return candidatos.stream().map(candidato -> {
            double frt = Ticket.promedioHorasHastaRespuesta(candidato.ci()).orElse(frtEquipo);
            double mttr = Ticket.promedioHorasHastaResolucion(candidato.ci()).orElse(mttrEquipo);
            long abiertos = Ticket.contarAbiertosDe(candidato.ci());
            double terminoFrt = frtEquipo > 0 ? frt / frtEquipo : 1.0;
            double terminoMttr = sla > 0 ? mttr / sla : 1.0;
            double puntaje = PESO_FRT * terminoFrt + PESO_MTTR * terminoMttr + PESO_ABIERTOS * abiertos;
            return new Puntuado(candidato, puntaje, abiertos);
        }).toList();
    }

    private Usuario usuario(Usuario.Cobertura cobertura) {
        Optional<Usuario> usuario = Usuario.buscarPorCi(cobertura.ci());
        return usuario.orElseThrow();
    }
}
