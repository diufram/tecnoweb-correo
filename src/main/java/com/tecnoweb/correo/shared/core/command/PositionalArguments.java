package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.CommandParamValue;
import com.tecnoweb.correo.shared.core.dto.ParamType;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps positional arguments ({@code COMMAND["a","b"]}) to the named parameters of each command,
 * so both syntaxes share the same validation and execution path.
 */
final class PositionalArguments {

    private static final String WILDCARD = "*";

    private static final List<String> NO_PARAMS = List.of();
    private static final List<String> ID = List.of("id");
    private static final List<String> ACTIVE_FILTER = List.of("activo", "todos");
    private static final List<String> DATE_RANGE = List.of("desde", "hasta");
    private static final List<String> USER_FIELDS = List.of(
            "nombre", "apellido", "correo", "sesion", "rol", "moodle_user_id", "categoria", "prioridad");

    private static final Map<String, List<String>> ORDER = Map.ofEntries(
            Map.entry("HELP", NO_PARAMS),
            Map.entry("LIST_ROLES", List.of("es_interno")),
            Map.entry("LIST_USUARIO", ACTIVE_FILTER),
            Map.entry("SHOW_USUARIO", ID),
            Map.entry("INSERT_USUARIO", USER_FIELDS),
            Map.entry("UPDATE_USUARIO", concat(ID, USER_FIELDS, List.of("activo"))),
            Map.entry("DELETE_USUARIO", ID),
            Map.entry("LIST_CATEGORIA", ACTIVE_FILTER),
            Map.entry("SHOW_CATEGORIA", ID),
            Map.entry("INSERT_CATEGORIA", List.of("nombre", "descripcion")),
            Map.entry("UPDATE_CATEGORIA", List.of("id", "nombre", "descripcion", "activo")),
            Map.entry("DELETE_CATEGORIA", ID),
            Map.entry("LIST_PRIORIDAD", ACTIVE_FILTER),
            Map.entry("SHOW_PRIORIDAD", ID),
            Map.entry("INSERT_PRIORIDAD", List.of("nombre", "codigo", "peso", "horas")),
            Map.entry("UPDATE_PRIORIDAD", List.of("id", "nombre", "codigo", "peso", "horas", "activo")),
            Map.entry("DELETE_PRIORIDAD", ID),
            Map.entry("LIST_TICKET", NO_PARAMS),
            Map.entry("SHOW_TICKET", List.of("id", "page", "limit")),
            Map.entry("INSERT_TICKET", List.of("asunto", "descripcion", "categoria", "prioridad")),
            Map.entry("RESOLVER_TICKET", ID),
            Map.entry("CERRAR_TICKET", ID),
            Map.entry("BOT_PREGUNTAR", List.of("nueva", "texto")),
            Map.entry("BOT_RESUELTO", NO_PARAMS),
            Map.entry("LIST_FAQ", ACTIVE_FILTER),
            Map.entry("SHOW_FAQ", ID),
            Map.entry("INSERT_FAQ", List.of("pregunta", "respuesta")),
            Map.entry("UPDATE_FAQ", List.of("id", "pregunta", "respuesta", "activo")),
            Map.entry("DELETE_FAQ", ID),
            Map.entry("LIST_CONVERSACION", List.of("resuelto", "ticket")),
            Map.entry("AUDITAR_BOT", NO_PARAMS),
            Map.entry("METRICAS_FRT", DATE_RANGE),
            Map.entry("METRICAS_MTTR", DATE_RANGE),
            Map.entry("REPORTE_TICKETS", List.of("agrupar", "desde", "hasta")));

    private PositionalArguments() {
    }

    /**
     * Builds the named command from positional values. A lone {@code "*"} means "no filter".
     * Blank values are treated as not sent, like {@code key=""} in the named syntax.
     * Unknown commands are returned with no parameters so the caller reports them as unknown.
     */
    static CommandDTO resolve(String command, List<CommandParamValue> values) {
        List<String> keys = ORDER.get(command);
        if (keys == null) {
            return new CommandDTO(command, Map.of());
        }
        if (isWildcard(values)) {
            return new CommandDTO(command, Map.of());
        }
        if (values.size() > keys.size()) {
            throw new LexerException("Command '" + command + "' accepts at most " + keys.size()
                    + " positional parameter(s) (" + String.join(", ", keys) + "), but received " + values.size() + ".");
        }
        Map<String, CommandParamValue> parameters = new LinkedHashMap<>();
        for (int i = 0; i < values.size(); i++) {
            CommandParamValue value = values.get(i);
            boolean blank = value.getType() == ParamType.STRING && value.getRawValue().isBlank();
            if (!blank) {
                parameters.put(keys.get(i), value);
            }
        }
        return new CommandDTO(command, parameters);
    }

    private static boolean isWildcard(List<CommandParamValue> values) {
        return values.size() == 1
                && values.get(0).getType() == ParamType.STRING
                && WILDCARD.equals(values.get(0).getRawValue());
    }

    @SafeVarargs
    private static List<String> concat(List<String>... parts) {
        return Arrays.stream(parts).flatMap(List::stream).toList();
    }
}
