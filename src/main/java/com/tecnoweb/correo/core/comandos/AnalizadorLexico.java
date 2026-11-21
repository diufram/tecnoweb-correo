package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.ValorParametro;
import com.tecnoweb.correo.core.dto.TipoParametro;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.core.logging.Bitacora;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Interpreta el asunto de un correo: {@link #leerComando} comprueba la sintaxis y arma el comando,
 * y {@link #analizar} lo entrega al servicio que lo atiende. Siempre devuelve una respuesta
 * (también cuando hay un error); no envía correos.
 *
 * <p>
 * Sintaxis aceptada, leída con una máquina de estados:
 * {@code COMANDO[clave1=valor1, clave2=valor2]}, {@code COMANDO["a", 1]} (posicional, ver
 * {@link ArgumentosPosicionales}), {@code COMANDO[]} o {@code COMANDO[*]}.
 *
 * <p>
 * Valores aceptados:
 * <ul>
 * <li>Textos entre comillas dobles ({@code "texto"}) con escapes ({@code \"}, {@code \\}, {@code \n},
 * {@code \r}, {@code \t})</li>
 * <li>Enteros sin comillas ({@code 1}, {@code 20})</li>
 * <li>Booleanos sin comillas ({@code true}, {@code false})</li>
 * <li>Listas homogéneas ({@code [1,2,3]}, {@code ["a","b"]} o {@code []})</li>
 * </ul>
 */
public class AnalizadorLexico {

    private static final String ORIGEN_LOG = "ANALIZADOR";

    private final List<ServicioComandos> servicios;

    public AnalizadorLexico(List<ServicioComandos> servicios) {
        this.servicios = servicios;
    }

    public RespuestaDTO analizar(CorreoEntrante correo) {
        ComandoDTO comando;
        try {
            comando = leerComando(correo.asunto());
        } catch (ErrorLexico ex) {
            Bitacora.advertir(ORIGEN_LOG, "analizar: la sintaxis del asunto '" + correo.asunto() + "' enviado por "
                    + correo.remitente() + " es incorrecta. Detalle: " + ex.getMessage());
            return ServicioComandos.respuestaError("Sintaxis incorrecta: " + ex.getMessage(), null);
        }

        Optional<ServicioComandos> servicio = servicios.stream()
                .filter(candidato -> candidato.atiende(comando.getComando()))
                .findFirst();
        if (servicio.isEmpty()) {
            Bitacora.advertir(ORIGEN_LOG, "analizar: ningún servicio atiende el comando '" + comando.getComando()
                    + "' enviado por " + correo.remitente());
            return ServicioComandos.respuestaError("El comando '" + comando.getComando()
                    + "' no existe. Usa AYUDA[*] para ver los comandos disponibles.", null);
        }
        return ejecutar(servicio.get(), comando.conRemitente(correo.remitente()));
    }

    private RespuestaDTO ejecutar(ServicioComandos servicio, ComandoDTO comando) {
        try {
            RespuestaDTO respuesta = servicio.ejecutar(comando);
            registrarResultado(comando, respuesta);
            return respuesta;
        } catch (RuntimeException ex) {
            Bitacora.error(ORIGEN_LOG, "ejecutar: falló de forma inesperada el comando '" + comando.getComando()
                    + "' enviado por " + comando.getRemitente() + ". Detalle: " + ex.getMessage(), ex);
            return ServicioComandos.respuestaError("Error inesperado del sistema: " + ex.getMessage(), null);
        }
    }

    private static void registrarResultado(ComandoDTO comando, RespuestaDTO respuesta) {
        if (respuesta.getError() != null) {
            Bitacora.advertir(ORIGEN_LOG, "registrarResultado: el comando '" + comando.getComando() + "' enviado por "
                    + comando.getRemitente() + " terminó con un error: " + respuesta.getError());
            return;
        }
        Bitacora.informar(ORIGEN_LOG, "registrarResultado: el comando '" + comando.getComando() + "' enviado por "
                + comando.getRemitente() + " se ejecutó correctamente");
    }

    public static ComandoDTO leerComando(String rawSubject) {
        if (rawSubject == null || rawSubject.isBlank()) {
            throw new ErrorLexico("Email subject is empty. Expected COMMAND[key=value,...] or HELP[].");
        }

        int len = rawSubject.length();
        int pos = saltarEspacios(rawSubject, 0);

        int commandStart = pos;
        if (pos >= len || !esInicioIdentificador(rawSubject.charAt(pos))) {
            throw new ErrorLexico("Command must start with an ASCII letter at position " + pos + ".");
        }
        while (pos < len && esCaracterIdentificador(rawSubject.charAt(pos))) {
            pos++;
        }
        String command = rawSubject.substring(commandStart, pos).toUpperCase(Locale.ROOT);

        pos = saltarEspacios(rawSubject, pos);
        if (pos >= len || rawSubject.charAt(pos) != '[') {
            throw new ErrorLexico("Expected '[' after command '" + command + "' at position " + pos + ".");
        }
        pos++; // consume '['

        pos = saltarEspacios(rawSubject, pos);
        Map<String, ValorParametro> parameters = new LinkedHashMap<>();
        Set<String> seenKeys = new HashSet<>();

        if (pos < len && rawSubject.charAt(pos) == '*') {
            pos = saltarEspacios(rawSubject, pos + 1);
            if (pos >= len || rawSubject.charAt(pos) != ']') {
                throw new ErrorLexico("After '*' only ']' is allowed in command '" + command + "'.");
            }
            pos++; // consume ']'
            validarFinal(rawSubject, pos);
            return new ComandoDTO(command, parameters);
        }

        if (pos < len && rawSubject.charAt(pos) == ']') {
            pos++; // consume ']'
            validarFinal(rawSubject, pos);
            return new ComandoDTO(command, parameters);
        }

        if (esInicioPosicional(rawSubject, pos)) {
            return leerPosicional(rawSubject, pos, command);
        }

        while (true) {
            pos = saltarEspacios(rawSubject, pos);
            if (pos >= len) {
                throw new ErrorLexico("Unexpected end of subject before closing ']' in command '" + command + "'.");
            }
            if (!esInicioIdentificador(rawSubject.charAt(pos)) && rawSubject.charAt(pos) != '_') {
                throw new ErrorLexico(
                        "Expected parameter name (key=value) at position " + pos + " in command '" + command + "'.");
            }

            int keyStart = pos;
            while (pos < len && esCaracterIdentificador(rawSubject.charAt(pos))) {
                pos++;
            }
            String key = rawSubject.substring(keyStart, pos).toLowerCase(Locale.ROOT);
            if (!seenKeys.add(key)) {
                throw new ErrorLexico("Duplicate parameter '" + key + "' in command '" + command + "'.");
            }

            pos = saltarEspacios(rawSubject, pos);
            if (pos >= len || rawSubject.charAt(pos) != '=') {
                throw new ErrorLexico("Expected '=' after parameter '" + key + "' at position " + pos + ".");
            }
            pos++; // consume '='
            pos = saltarEspacios(rawSubject, pos);

            if (pos >= len) {
                throw new ErrorLexico("Missing value after '" + key + "='.");
            }

            // An empty value (key= or key="") means "not sent": the parameter is left out.
            int valueEnd = pos;
            if (!esDelimitador(rawSubject.charAt(pos))) {
                FragmentoLeido valueToken = leerValor(rawSubject, pos, key, true);
                if (!esTextoVacio(valueToken.value())) {
                    parameters.put(key, valueToken.value());
                }
                valueEnd = valueToken.nextPos();
            }
            pos = saltarEspacios(rawSubject, valueEnd);

            if (pos >= len) {
                throw new ErrorLexico("Expected ',' or ']' after parameter '" + key + "'.");
            }

            char delimiter = rawSubject.charAt(pos);
            if (delimiter == ']') {
                pos++; // consume ']'
                break;
            }
            if (delimiter == ',') {
                pos++; // consume ','
                pos = saltarEspacios(rawSubject, pos);
                if (pos < len && rawSubject.charAt(pos) == ']') {
                    throw new ErrorLexico("Trailing comma before ']' is not allowed at position " + pos + ".");
                }
                continue;
            }
            throw new ErrorLexico(
                    "Expected ',' or ']' after parameter '" + key + "' at position " + pos + ", found '" + delimiter
                            + "'.");
        }

        validarFinal(rawSubject, pos);
        return new ComandoDTO(command, parameters);
    }

    /** Positional syntax: the first token is a value, not a {@code key=} pair. */
    private static boolean esInicioPosicional(String input, int pos) {
        if (pos >= input.length()) {
            return false;
        }
        char ch = input.charAt(pos);
        if (!esInicioIdentificador(ch) && ch != '_') {
            return true;
        }
        int end = pos;
        while (end < input.length() && esCaracterIdentificador(input.charAt(end))) {
            end++;
        }
        end = saltarEspacios(input, end);
        return end >= input.length() || input.charAt(end) != '=';
    }

    /** Parses {@code COMMAND["a", 1, true, ...]}; {@code startPos} points at the first value. */
    private static ComandoDTO leerPosicional(String input, int startPos, String command) {
        int len = input.length();
        int pos = startPos;
        List<ValorParametro> values = new ArrayList<>();

        while (true) {
            pos = saltarEspacios(input, pos);
            if (pos >= len) {
                throw new ErrorLexico("Unexpected end of subject before closing ']' in command '" + command + "'.");
            }
            FragmentoLeido token = leerValorPosicional(input, pos, values.size() + 1);
            values.add(token.value());
            pos = saltarEspacios(input, token.nextPos());
            if (pos >= len) {
                throw new ErrorLexico("Expected ',' or ']' after parameter " + values.size() + ".");
            }

            char delimiter = input.charAt(pos);
            pos++;
            if (delimiter == ']') {
                break;
            }
            if (delimiter != ',') {
                throw new ErrorLexico("Expected ',' or ']' after parameter " + values.size()
                        + " at position " + (pos - 1) + ", found '" + delimiter + "'.");
            }
            pos = saltarEspacios(input, pos);
            if (pos < len && input.charAt(pos) == ']') {
                throw new ErrorLexico("Trailing comma before ']' is not allowed at position " + pos + ".");
            }
        }

        validarFinal(input, pos);
        return ArgumentosPosicionales.resolver(command, values);
    }

    private static FragmentoLeido leerValorPosicional(String input, int pos, int index) {
        if (input.charAt(pos) == '*') {
            return new FragmentoLeido(ValorParametro.deTexto("*"), pos + 1);
        }
        return leerValor(input, pos, "parameter " + index, true);
    }

    private static boolean esDelimitador(char ch) {
        return ch == ',' || ch == ']';
    }

    private static boolean esTextoVacio(ValorParametro value) {
        return value.getTipo() == TipoParametro.TEXTO && value.getValorCrudo().isBlank();
    }

    private static FragmentoLeido leerValor(String input, int pos, String key, boolean allowArraysAndBooleans) {
        char ch = input.charAt(pos);
        if (ch == '"') {
            return leerTexto(input, pos, key);
        }
        if (ch == '[') {
            if (!allowArraysAndBooleans) {
                throw new ErrorLexico("Nested arrays are not allowed inside '" + key + "'.");
            }
            return leerLista(input, pos, key);
        }
        if (esInicioEntero(input, pos)) {
            return leerEntero(input, pos, key);
        }
        if (allowArraysAndBooleans && esLetraAscii(ch)) {
            return leerBooleano(input, pos, key);
        }
        throw new ErrorLexico(
                "Invalid value for '" + key + "' at position " + pos
                        + ". Use \"text\" for strings, 123 for integers, true/false for booleans, or [...] for arrays.");
    }

    private static FragmentoLeido leerTexto(String input, int startPos, String key) {
        int pos = startPos + 1; // consume opening '"'
        int len = input.length();
        StringBuilder value = new StringBuilder();
        while (pos < len) {
            char current = input.charAt(pos);
            if (current == '\\') {
                if (pos + 1 >= len) {
                    throw new ErrorLexico("Trailing escape '\\' in unclosed string for '" + key + "'.");
                }
                value.append(decodificarEscape(input.charAt(pos + 1)));
                pos += 2;
            } else if (current == '"') {
                return new FragmentoLeido(ValorParametro.deTexto(value.toString()), pos + 1);
            } else {
                value.append(current);
                pos++;
            }
        }
        throw new ErrorLexico("Unclosed string literal for parameter '" + key + "'.");
    }

    private static FragmentoLeido leerEntero(String input, int startPos, String key) {
        int pos = startPos;
        int len = input.length();
        if (input.charAt(pos) == '-') {
            pos++;
        }
        int digitStart = pos;
        while (pos < len && Character.isDigit(input.charAt(pos))) {
            pos++;
        }
        if (pos == digitStart) {
            throw new ErrorLexico("Invalid integer value for parameter '" + key + "' at position " + startPos + ".");
        }
        if (pos < len) {
            char next = input.charAt(pos);
            if (next == '.' || esCaracterIdentificador(next)) {
                throw new ErrorLexico(
                        "Invalid integer literal for '" + key + "' near position " + pos
                                + " (decimals or letters are not allowed).");
            }
        }
        return new FragmentoLeido(ValorParametro.deEntero(input.substring(startPos, pos)), pos);
    }

    private static FragmentoLeido leerBooleano(String input, int startPos, String key) {
        int pos = startPos;
        int len = input.length();
        while (pos < len && esLetraAscii(input.charAt(pos))) {
            pos++;
        }
        if (pos < len && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '_')) {
            throw new ErrorLexico(
                    "Invalid unquoted value for '" + key + "' at position " + startPos
                            + ". Strings must be enclosed in double quotes \"...\".");
        }
        String word = input.substring(startPos, pos).toLowerCase(Locale.ROOT);
        if ("true".equals(word) || "false".equals(word)) {
            return new FragmentoLeido(ValorParametro.deBooleano(word), pos);
        }
        throw new ErrorLexico(
                "Invalid unquoted token '" + input.substring(startPos, pos) + "' for '" + key
                        + "'. Strings must be enclosed in double quotes \"...\"; unquoted values may only be integers or true/false.");
    }

    private static FragmentoLeido leerLista(String input, int startPos, String key) {
        int pos = saltarEspacios(input, startPos + 1); // consume '['
        int len = input.length();

        if (pos < len && input.charAt(pos) == ']') {
            return new FragmentoLeido(ValorParametro.listaVacia(), pos + 1);
        }

        List<String> items = new ArrayList<>();
        TipoParametro elementType = null;

        while (true) {
            pos = saltarEspacios(input, pos);
            if (pos >= len) {
                throw new ErrorLexico("Unclosed array '[' for parameter '" + key + "'.");
            }
            FragmentoLeido itemToken = leerValor(input, pos, key, false);
            TipoParametro currentType = itemToken.value().getTipo();
            if (currentType != TipoParametro.ENTERO && currentType != TipoParametro.TEXTO) {
                throw new ErrorLexico("Array '" + key + "' supports only integers or quoted strings.");
            }
            if (elementType == null) {
                elementType = currentType;
            } else if (elementType != currentType) {
                throw new ErrorLexico(
                        "Array '" + key + "' cannot mix types: expected all "
                                + (elementType == TipoParametro.ENTERO ? "integers" : "quoted strings") + ".");
            }

            items.add(itemToken.value().getValorCrudo());
            pos = saltarEspacios(input, itemToken.nextPos());
            if (pos >= len) {
                throw new ErrorLexico("Expected ',' or ']' inside array '" + key + "'.");
            }

            char delimiter = input.charAt(pos);
            if (delimiter == ']') {
                pos++; // consume ']'
                break;
            }
            if (delimiter == ',') {
                pos++; // consume ','
                pos = saltarEspacios(input, pos);
                if (pos < len && input.charAt(pos) == ']') {
                    throw new ErrorLexico("Trailing comma inside array '" + key + "' is not allowed.");
                }
                continue;
            }
            throw new ErrorLexico("Expected ',' or ']' inside array '" + key + "' at position " + pos + ".");
        }

        ValorParametro arrayValue = elementType == TipoParametro.ENTERO
                ? ValorParametro.deListaEnteros(items)
                : ValorParametro.deListaTextos(items);
        return new FragmentoLeido(arrayValue, pos);
    }

    private static void validarFinal(String input, int startPos) {
        int pos = saltarEspacios(input, startPos);
        if (pos < input.length() && input.charAt(pos) == ';') {
            pos++;
            pos = saltarEspacios(input, pos);
        }
        if (pos < input.length()) {
            throw new ErrorLexico(
                    "Unexpected trailing characters after ']': '" + input.substring(pos) + "'.");
        }
    }

    private static int saltarEspacios(String input, int pos) {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private static boolean esLetraAscii(char ch) {
        return (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z');
    }

    private static boolean esInicioIdentificador(char ch) {
        return esLetraAscii(ch);
    }

    private static boolean esCaracterIdentificador(char ch) {
        return esLetraAscii(ch) || (ch >= '0' && ch <= '9') || ch == '_';
    }

    private static boolean esInicioEntero(String input, int pos) {
        char ch = input.charAt(pos);
        if (Character.isDigit(ch)) {
            return true;
        }
        return ch == '-' && pos + 1 < input.length() && Character.isDigit(input.charAt(pos + 1));
    }

    private static char decodificarEscape(char escaped) {
        return switch (escaped) {
            case '"' -> '"';
            case '\\' -> '\\';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            default -> escaped;
        };
    }

    private record FragmentoLeido(ValorParametro value, int nextPos) {
    }
}
