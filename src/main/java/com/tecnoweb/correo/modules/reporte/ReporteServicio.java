package com.tecnoweb.correo.modules.reporte;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.Periodo;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ReporteServicio {
    private static final List<String> CRITERIOS = List.of("estado", "categoria", "tecnico");
    private static final String[] ENCABEZADO_TICKETS = {"Grupo", "Tickets", "Resueltos", "Porcentaje"};
    private static final String[] ENCABEZADO_BOT = {"Indicador", "Valor"};
    private static final String SIN_DATOS = "N/D";
    private static final int FAQ_MAS_USADAS = 5;

    private final TicketRepositorio tickets;
    private final AsignacionRepositorio asignaciones;
    private final ConversacionRepositorio conversaciones;

    public ReporteServicio(TicketRepositorio tickets, AsignacionRepositorio asignaciones,
            ConversacionRepositorio conversaciones) {
        this.tickets = tickets;
        this.asignaciones = asignaciones;
        this.conversaciones = conversaciones;
    }

    public RespuestaDTO reporteTicket(ComandoDTO comando) {
        comando.verificarCantidad(3);
        String criterio = comando.campo(0, "agrupar").opcional().texto().orElse("estado");
        Periodo periodo = comando.periodo(1);
        if (!CRITERIOS.contains(criterio)) {
            throw new ErrorComando("El valor de 'agrupar' no es válido. Valores válidos: "
                    + String.join(", ", CRITERIOS) + ".");
        }

        List<Ticket> delPeriodo = tickets.listar().stream()
                .filter(ticket -> periodo.contiene(ticket.getFechaCreacion()))
                .toList();
        Function<Ticket, String> grupo = criterio.equals("tecnico") ? agruparPorTecnico() : agruparPorCriterio(criterio);
        return armarRespuesta("Tickets por " + criterio, delPeriodo, grupo);
    }

    public RespuestaDTO reporteBot(ComandoDTO comando) {
        comando.verificarCantidad(2);
        Periodo periodo = comando.periodo(0);
        List<Conversacion> delPeriodo = conversaciones.listar().stream()
                .filter(conversacion -> periodo.contiene(conversacion.getFechaCreacion()))
                .toList();
        return armarRespuesta("Estadísticas del bot", delPeriodo);
    }

    private Function<Ticket, String> agruparPorTecnico() {
        Map<Long, Usuario> tecnicos = asignaciones.listarActivas().stream()
                .collect(Collectors.toMap(asignacion -> asignacion.getTicket().getId(),
                        asignacion -> asignacion.getUsuario()));
        return ticket -> tecnicos.containsKey(ticket.getId())
                ? tecnicos.get(ticket.getId()).getNombre() + " " + tecnicos.get(ticket.getId()).getApellido()
                : "Sin asignar";
    }

    private static Function<Ticket, String> agruparPorCriterio(String criterio) {
        if (criterio.equals("categoria")) {
            return ticket -> ticket.getCategoria() == null ? "Sin categoría" : ticket.getCategoria().getNombre();
        }
        return Ticket::getEstado;
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Ticket> delPeriodo, Function<Ticket, String> grupo) {
        Map<String, List<Ticket>> grupos = delPeriodo.stream().collect(Collectors.groupingBy(grupo));
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_TICKETS);
        grupos.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, List<Ticket>> entrada) -> entrada.getValue().size())
                        .reversed().thenComparing(Map.Entry::getKey))
                .forEach(entrada -> filas.add(fila(entrada.getKey(), entrada.getValue(), delPeriodo.size())));
        filas.add(fila("Total", delPeriodo, delPeriodo.size()));
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }

    private static String[] fila(String nombre, List<Ticket> grupo, int total) {
        long resueltos = grupo.stream().filter(ticket -> ticket.getFechaResuelto() != null).count();
        return new String[] {nombre, String.valueOf(grupo.size()), String.valueOf(resueltos),
            porcentaje(grupo.size(), total, "0.0 %")};
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Conversacion> delPeriodo) {
        long total = delPeriodo.size();
        long resueltas = contar(delPeriodo, "resuelta");
        long escaladas = contar(delPeriodo, "escalada");
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_BOT);
        filas.add(new String[] {"Conversaciones en el período", String.valueOf(total)});
        filas.add(new String[] {"Resueltas por el bot", String.valueOf(resueltas)});
        filas.add(new String[] {"Escaladas a ticket", String.valueOf(escaladas)});
        filas.add(new String[] {"Abiertas", String.valueOf(contar(delPeriodo, "abierta"))});
        filas.add(new String[] {"Tasa de resolución del bot", porcentaje(resueltas, total, SIN_DATOS)});
        filas.add(new String[] {"Tasa de escalamiento", porcentaje(escaladas, total, SIN_DATOS)});

        Map<String, String> masUsadas = new LinkedHashMap<>();
        Map<String, Long> usos = delPeriodo.stream()
                .filter(conversacion -> conversacion.getFaq() != null)
                .collect(Collectors.groupingBy(conversacion -> conversacion.getFaq().getPregunta(),
                        Collectors.counting()));
        usos.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<String, Long> entrada) -> entrada.getValue()).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(FAQ_MAS_USADAS)
                .forEach(entrada -> masUsadas.put(entrada.getKey(), entrada.getValue() + " conversaciones"));
        RespuestaDTO respuesta = new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
        respuesta.setSubtituloSeccion("FAQ más usadas");
        respuesta.setCamposResumen(masUsadas);
        return respuesta;
    }

    private static long contar(List<Conversacion> conversaciones, String estado) {
        return conversaciones.stream().filter(conversacion -> conversacion.getEstado().equals(estado)).count();
    }

    private static String porcentaje(long parte, long total, String sinDatos) {
        return total == 0 ? sinDatos : String.format(Locale.ROOT, "%.1f %%", parte * 100.0 / total);
    }
}
