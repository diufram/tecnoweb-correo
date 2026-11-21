package com.tecnoweb.correo.modules.indicador;

import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.Periodo;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class IndicadorServicio {
    private static final String[] ENCABEZADO = {"Indicador", "Valor"};
    private static final String SIN_DATOS = "N/D";
    private static final String[] ETIQUETAS_FRT = {"Con primera respuesta", "Sin respuesta", "FRT promedio",
        "FRT mediana", "Respuesta más rápida", "Respuesta más lenta"};
    private static final String[] ETIQUETAS_MTTR = {"Resueltos", "Sin resolver", "MTTR promedio", "MTTR mediana",
        "Resolución más rápida", "Resolución más lenta"};

    private final TicketRepositorio tickets;
    private final ConversacionRepositorio conversaciones;

    public IndicadorServicio(TicketRepositorio tickets, ConversacionRepositorio conversaciones) {
        this.tickets = tickets;
        this.conversaciones = conversaciones;
    }

    public RespuestaDTO calcularFrt(ComandoDTO comando) {
        comando.verificarCantidad(2);
        Periodo periodo = comando.periodo(0);
        List<Ticket> delPeriodo = tickets.listar().stream()
                .filter(ticket -> periodo.contiene(ticket.getFechaCreacion()))
                .toList();
        Map<Long, LocalDateTime> primerasRespuestas = conversaciones.listarPrimerasRespuestas();
        List<Duration> duraciones = delPeriodo.stream()
                .filter(ticket -> primerasRespuestas.containsKey(ticket.getConversacion().getId()))
                .map(ticket -> Duration.between(ticket.getFechaCreacion(),
                        primerasRespuestas.get(ticket.getConversacion().getId())))
                .toList();
        return armarRespuesta("Métricas FRT (First Response Time)", ETIQUETAS_FRT, delPeriodo.size(), duraciones);
    }

    public RespuestaDTO calcularMttr(ComandoDTO comando) {
        comando.verificarCantidad(2);
        Periodo periodo = comando.periodo(0);
        List<Ticket> delPeriodo = tickets.listar().stream()
                .filter(ticket -> periodo.contiene(ticket.getFechaCreacion()))
                .toList();
        List<Duration> duraciones = delPeriodo.stream()
                .filter(ticket -> ticket.getFechaResuelto() != null)
                .map(ticket -> Duration.between(ticket.getFechaCreacion(), ticket.getFechaResuelto()))
                .toList();
        return armarRespuesta("Métricas MTTR (Mean Time To Resolution)", ETIQUETAS_MTTR, delPeriodo.size(),
                duraciones);
    }

    private static RespuestaDTO armarRespuesta(String titulo, String[] etiquetas, int total,
            List<Duration> duraciones) {
        List<Duration> ordenadas = duraciones.stream().sorted().toList();
        Optional<Duration> promedio = ordenadas.isEmpty() ? Optional.empty()
                : Optional.of(Duration.ofMillis((long) ordenadas.stream().mapToLong(Duration::toMillis)
                        .average().orElse(0)));
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        filas.add(new String[] {"Tickets en el período", String.valueOf(total)});
        filas.add(new String[] {etiquetas[0], String.valueOf(ordenadas.size())});
        filas.add(new String[] {etiquetas[1], String.valueOf(total - ordenadas.size())});
        filas.add(new String[] {etiquetas[2], formatear(promedio)});
        filas.add(new String[] {etiquetas[3], formatear(mediana(ordenadas))});
        filas.add(new String[] {etiquetas[4], formatear(ordenadas.stream().findFirst())});
        filas.add(new String[] {etiquetas[5], formatear(ordenadas.stream().reduce((primera, ultima) -> ultima))});
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }

    private static Optional<Duration> mediana(List<Duration> ordenadas) {
        if (ordenadas.isEmpty()) {
            return Optional.empty();
        }
        int medio = ordenadas.size() / 2;
        if (ordenadas.size() % 2 == 1) {
            return Optional.of(ordenadas.get(medio));
        }
        return Optional.of(ordenadas.get(medio - 1).plus(ordenadas.get(medio)).dividedBy(2));
    }

    private static String formatear(Optional<Duration> duracion) {
        if (duracion.isEmpty()) {
            return SIN_DATOS;
        }
        long dias = duracion.get().toDays();
        long horas = duracion.get().toHoursPart();
        long minutos = duracion.get().toMinutesPart();
        if (dias > 0) {
            return dias + " d " + horas + " h " + minutos + " min";
        }
        if (horas > 0) {
            return horas + " h " + minutos + " min";
        }
        return minutos + " min";
    }
}
