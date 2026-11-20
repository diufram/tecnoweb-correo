package com.tecnoweb.correo.shared.core.command;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categories.services.CategoryService;
import com.tecnoweb.correo.modules.priorities.services.PriorityService;
import com.tecnoweb.correo.modules.roles.services.RoleService;
import com.tecnoweb.correo.modules.users.services.UserService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every registered command must reject: a missing required parameter, a wrong value type,
 * a blank string and an unknown parameter, and must accept its valid baseline.
 */
class CommandValidationMatrixTest {

    private enum Kind {
        STRING("\"texto\"", "1", "must be a quoted string"),
        EMAIL("\"ana@uagrm.edu.bo\"", "1", "must be a quoted string"),
        INT("1", "\"1\"", "must be an unquoted integer"),
        BOOL("true", "\"true\"", "must be an unquoted boolean"),
        INT_ARRAY("[1]", "\"1\"", "must be a non-empty integer array");

        final String valid;
        final String wrong;
        final String wrongTypeMessage;

        Kind(String valid, String wrong, String wrongTypeMessage) {
            this.valid = valid;
            this.wrong = wrong;
            this.wrongTypeMessage = wrongTypeMessage;
        }

        boolean isText() {
            return this == STRING || this == EMAIL;
        }
    }

    private record Param(String name, Kind kind) {
    }

    /** Empty forms of a value: {@code key=}, {@code key=""} and {@code key="   "}. */
    private static final List<String> EMPTY_VALUES = List.of("", "\"\"", "\"   \"");

    private static final Map<String, List<Param>> REQUIRED = buildRequiredParameters();

    private static final Map<String, List<String>> OPTIONAL = Map.ofEntries(
            Map.entry("LIST_ROLES", List.of("es_interno")),
            Map.entry("LIST_USUARIO", List.of("activo", "todos", "filtro")),
            Map.entry("LIST_CATEGORIA", List.of("activo", "todos", "filtro")),
            Map.entry("LIST_PRIORIDAD", List.of("activo", "todos", "filtro")),
            Map.entry("LIST_FAQ", List.of("activo", "todos", "filtro")),
            Map.entry("LIST_CONVERSACION", List.of("resuelto", "ticket")),
            Map.entry("INSERT_USUARIO", List.of("moodle_user_id", "categoria", "prioridad")),
            Map.entry("UPDATE_USUARIO", List.of("moodle_user_id", "categoria", "prioridad", "activo")),
            Map.entry("INSERT_CATEGORIA", List.of("descripcion")),
            Map.entry("UPDATE_CATEGORIA", List.of("descripcion", "activo")),
            Map.entry("UPDATE_PRIORIDAD", List.of("activo")),
            Map.entry("UPDATE_FAQ", List.of("activo")),
            Map.entry("SHOW_TICKET", List.of("page", "limit")));

    private final LexicalAnalyzer analyzer = new LexicalAnalyzer(
            new CategoryService(),
            new PriorityService(),
            new RoleService(),
            new UserService(),
            new SMTPService(null),
            () -> null);

    private static Map<String, List<Param>> buildRequiredParameters() {
        Map<String, List<Param>> spec = new LinkedHashMap<>();
        for (String listCommand : List.of("LIST_ROLES", "LIST_USUARIO", "LIST_CATEGORIA", "LIST_PRIORIDAD",
                "LIST_TICKET", "LIST_FAQ", "LIST_CONVERSACION", "BOT_RESUELTO", "AUDITAR_BOT", "METRICAS_FRT", "METRICAS_MTTR",
                "REPORTE_TICKETS")) {
            spec.put(listCommand, List.of());
        }
        for (String idCommand : List.of("SHOW_USUARIO", "DELETE_USUARIO", "SHOW_CATEGORIA", "DELETE_CATEGORIA",
                "SHOW_PRIORIDAD", "DELETE_PRIORIDAD", "SHOW_TICKET", "SHOW_FAQ", "DELETE_FAQ", "RESOLVER_TICKET", "CERRAR_TICKET")) {
            spec.put(idCommand, List.of(new Param("id", Kind.INT)));
        }
        List<Param> userFields = List.of(
                new Param("nombre", Kind.STRING), new Param("apellido", Kind.STRING),
                new Param("correo", Kind.EMAIL), new Param("sesion", Kind.BOOL), new Param("rol", Kind.STRING));
        spec.put("INSERT_USUARIO", userFields);
        spec.put("UPDATE_USUARIO", List.of(new Param("id", Kind.INT)));
        spec.put("INSERT_CATEGORIA", List.of(new Param("nombre", Kind.STRING)));
        spec.put("UPDATE_CATEGORIA", withId(List.of(new Param("nombre", Kind.STRING))));
        List<Param> priorityFields = List.of(
                new Param("nombre", Kind.STRING), new Param("codigo", Kind.STRING),
                new Param("peso", Kind.INT), new Param("horas", Kind.INT));
        spec.put("INSERT_PRIORIDAD", priorityFields);
        spec.put("UPDATE_PRIORIDAD", withId(priorityFields));
        spec.put("INSERT_TICKET", List.of(
                new Param("asunto", Kind.STRING), new Param("descripcion", Kind.STRING),
                new Param("categoria", Kind.INT_ARRAY), new Param("prioridad", Kind.INT)));
        spec.put("BOT_PREGUNTAR", List.of(new Param("nueva", Kind.BOOL), new Param("texto", Kind.STRING)));
        List<Param> faqFields = List.of(new Param("pregunta", Kind.STRING), new Param("respuesta", Kind.STRING));
        spec.put("INSERT_FAQ", faqFields);
        spec.put("UPDATE_FAQ", withId(faqFields));
        return spec;
    }

    private static List<Param> withId(List<Param> fields) {
        List<Param> all = new ArrayList<>();
        all.add(new Param("id", Kind.INT));
        all.addAll(fields);
        return all;
    }

    private static String subject(String command, List<Param> params, String replacedName, String replacement) {
        String arguments = params.stream()
                .filter(param -> replacement != null || !param.name().equals(replacedName))
                .map(param -> param.name() + "=" + (param.name().equals(replacedName) ? replacement : param.kind().valid))
                .collect(Collectors.joining(", "));
        return command + "[" + arguments + "]";
    }

    private static String withOptional(String command, List<Param> baseline, String name, String value) {
        String arguments = baseline.stream()
                .map(param -> param.name() + "=" + param.kind().valid)
                .collect(Collectors.joining(", "));
        String optional = name + "=" + value;
        return command + "[" + (arguments.isEmpty() ? optional : arguments + ", " + optional) + "]";
    }

    static Stream<Arguments> invalidCommands() {
        List<Arguments> cases = new ArrayList<>();
        REQUIRED.forEach((command, params) -> {
            cases.add(Arguments.of(
                    subject(command, params, null, null).replaceAll("\\]$", params.isEmpty() ? "zzz=1]" : ", zzz=1]"),
                    "Unknown parameter 'zzz'"));
            for (Param param : params) {
                cases.add(Arguments.of(subject(command, params, param.name(), null),
                        "Missing required parameter '" + param.name() + "'"));
                cases.add(Arguments.of(subject(command, params, param.name(), param.kind().wrong),
                        param.kind().wrongTypeMessage));
                for (String emptyValue : EMPTY_VALUES) {
                    if ((emptyValue.isEmpty() && param.kind() != Kind.INT_ARRAY) || param.kind().isText()) {
                        cases.add(Arguments.of(subject(command, params, param.name(), emptyValue),
                                "Missing required parameter '" + param.name() + "'"));
                    }
                }
            }
        });
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidCommands")
    void rejectsInvalidInputAndExplainsWhy(String subject, String expectedMessage) {
        ResponseDTO response = analyzer.validateSchemaTypes(Lexer.parse(subject));

        assertNotNull(response, "must be rejected: " + subject);
        assertNotNull(response.getError());
        assertTrue(response.getError().contains(expectedMessage),
                "expected '" + expectedMessage + "' in: " + response.getError());
    }

    @Test
    void acceptsTheValidBaselineOfEveryCommand() {
        REQUIRED.forEach((command, params) -> {
            String subject = command + "[" + params.stream()
                    .map(param -> param.name() + "=" + param.kind().valid)
                    .collect(Collectors.joining(", ")) + "]";
            ResponseDTO response = analyzer.validateSchemaTypes(Lexer.parse(subject));
            assertNull(response == null ? null : response.getError(), "should be valid: " + subject);
        });
    }

    static Stream<Arguments> emptyOptionals() {
        List<Arguments> cases = new ArrayList<>();
        OPTIONAL.forEach((command, optionalNames) -> {
            List<Param> baseline = REQUIRED.get(command);
            for (String optionalName : optionalNames) {
                for (String emptyValue : EMPTY_VALUES) {
                    cases.add(Arguments.of(withOptional(command, baseline, optionalName, emptyValue)));
                }
            }
        });
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("emptyOptionals")
    void optionalParametersSentEmptyAreIgnored(String subject) {
        ResponseDTO response = analyzer.validateSchemaTypes(Lexer.parse(subject));

        assertNull(response, "empty optional must not fail: " + subject);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidOptionalTypes")
    void rejectsWrongTypesInOptionalFilters(String subject, String expectedMessage) {
        ResponseDTO response = analyzer.validateSchemaTypes(Lexer.parse(subject));

        assertNotNull(response, "must be rejected: " + subject);
        assertTrue(response.getError().contains(expectedMessage));
    }

    static Stream<Arguments> invalidOptionalTypes() {
        return Stream.of(
                Arguments.of("LIST_ROLES[es_interno=1]", "must be an unquoted boolean"),
                Arguments.of("LIST_CONVERSACION[resuelto=\"si\"]", "must be an unquoted boolean"),
                Arguments.of("LIST_CONVERSACION[ticket=1]", "must be an unquoted boolean"),
                Arguments.of("LIST_FAQ[activo=\"si\"]", "must be an unquoted boolean"),
                Arguments.of("UPDATE_FAQ[id=1, pregunta=\"x\", respuesta=\"y\", activo=\"si\"]",
                        "must be an unquoted boolean"));
    }
}
