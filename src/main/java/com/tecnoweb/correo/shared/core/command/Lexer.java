package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.CommandParamValue;
import com.tecnoweb.correo.shared.core.dto.ParamType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * State-machine lexical analyzer for mail Subject commands formatted as
 * {@code COMMAND[key1=value1, key2=value2, ...]}, {@code COMMAND["a", 1, ...]} (positional,
 * see {@link PositionalArguments}) or {@code COMMAND[]}.
 *
 * <p>
 * Supported value literals:
 * <ul>
 * <li>Strings in double quotes ({@code "text"}) with UTF-8 and escapes
 * ({@code \"}, {@code \\}, {@code \n}, {@code \r}, {@code \t})</li>
 * <li>Unquoted integers ({@code 1}, {@code 20})</li>
 * <li>Unquoted booleans ({@code true}, {@code false})</li>
 * <li>Homogeneous arrays ({@code [1,2,3]} or {@code ["a","b"]} or
 * {@code []})</li>
 * </ul>
 */
public final class Lexer {

    private Lexer() {
    }

    public static CommandDTO parse(String rawSubject) {
        if (rawSubject == null || rawSubject.isBlank()) {
            throw new LexerException("Email subject is empty. Expected COMMAND[key=value,...] or HELP[].");
        }

        int len = rawSubject.length();
        int pos = skipWhitespace(rawSubject, 0);

        int commandStart = pos;
        if (pos >= len || !isIdentifierStart(rawSubject.charAt(pos))) {
            throw new LexerException("Command must start with an ASCII letter at position " + pos + ".");
        }
        while (pos < len && isIdentifierChar(rawSubject.charAt(pos))) {
            pos++;
        }
        String command = rawSubject.substring(commandStart, pos).toUpperCase(Locale.ROOT);

        pos = skipWhitespace(rawSubject, pos);
        if (pos >= len || rawSubject.charAt(pos) != '[') {
            throw new LexerException("Expected '[' after command '" + command + "' at position " + pos + ".");
        }
        pos++; // consume '['

        pos = skipWhitespace(rawSubject, pos);
        Map<String, CommandParamValue> parameters = new LinkedHashMap<>();
        Set<String> seenKeys = new HashSet<>();

        if (pos < len && rawSubject.charAt(pos) == ']') {
            pos++; // consume ']'
            validateTrailing(rawSubject, pos);
            return new CommandDTO(command, parameters);
        }

        if (isPositionalStart(rawSubject, pos)) {
            return parsePositional(rawSubject, pos, command);
        }

        while (true) {
            pos = skipWhitespace(rawSubject, pos);
            if (pos >= len) {
                throw new LexerException("Unexpected end of subject before closing ']' in command '" + command + "'.");
            }
            if (!isIdentifierStart(rawSubject.charAt(pos)) && rawSubject.charAt(pos) != '_') {
                throw new LexerException(
                        "Expected parameter name (key=value) at position " + pos + " in command '" + command + "'.");
            }

            int keyStart = pos;
            while (pos < len && isIdentifierChar(rawSubject.charAt(pos))) {
                pos++;
            }
            String key = rawSubject.substring(keyStart, pos).toLowerCase(Locale.ROOT);
            if (!seenKeys.add(key)) {
                throw new LexerException("Duplicate parameter '" + key + "' in command '" + command + "'.");
            }

            pos = skipWhitespace(rawSubject, pos);
            if (pos >= len || rawSubject.charAt(pos) != '=') {
                throw new LexerException("Expected '=' after parameter '" + key + "' at position " + pos + ".");
            }
            pos++; // consume '='
            pos = skipWhitespace(rawSubject, pos);

            if (pos >= len) {
                throw new LexerException("Missing value after '" + key + "='.");
            }

            // An empty value (key= or key="") means "not sent": the parameter is left out.
            int valueEnd = pos;
            if (!isDelimiter(rawSubject.charAt(pos))) {
                ParseToken valueToken = parseValue(rawSubject, pos, key, true);
                if (!isBlankText(valueToken.value())) {
                    parameters.put(key, valueToken.value());
                }
                valueEnd = valueToken.nextPos();
            }
            pos = skipWhitespace(rawSubject, valueEnd);

            if (pos >= len) {
                throw new LexerException("Expected ',' or ']' after parameter '" + key + "'.");
            }

            char delimiter = rawSubject.charAt(pos);
            if (delimiter == ']') {
                pos++; // consume ']'
                break;
            }
            if (delimiter == ',') {
                pos++; // consume ','
                pos = skipWhitespace(rawSubject, pos);
                if (pos < len && rawSubject.charAt(pos) == ']') {
                    throw new LexerException("Trailing comma before ']' is not allowed at position " + pos + ".");
                }
                continue;
            }
            throw new LexerException(
                    "Expected ',' or ']' after parameter '" + key + "' at position " + pos + ", found '" + delimiter
                            + "'.");
        }

        validateTrailing(rawSubject, pos);
        return new CommandDTO(command, parameters);
    }

    /** Positional syntax: the first token is a value, not a {@code key=} pair. */
    private static boolean isPositionalStart(String input, int pos) {
        if (pos >= input.length()) {
            return false;
        }
        char ch = input.charAt(pos);
        if (!isIdentifierStart(ch) && ch != '_') {
            return true;
        }
        int end = pos;
        while (end < input.length() && isIdentifierChar(input.charAt(end))) {
            end++;
        }
        end = skipWhitespace(input, end);
        return end >= input.length() || input.charAt(end) != '=';
    }

    /** Parses {@code COMMAND["a", 1, true, ...]}; {@code startPos} points at the first value. */
    private static CommandDTO parsePositional(String input, int startPos, String command) {
        int len = input.length();
        int pos = startPos;
        List<CommandParamValue> values = new ArrayList<>();

        while (true) {
            pos = skipWhitespace(input, pos);
            if (pos >= len) {
                throw new LexerException("Unexpected end of subject before closing ']' in command '" + command + "'.");
            }
            ParseToken token = parsePositionalValue(input, pos, values.size() + 1);
            values.add(token.value());
            pos = skipWhitespace(input, token.nextPos());
            if (pos >= len) {
                throw new LexerException("Expected ',' or ']' after parameter " + values.size() + ".");
            }

            char delimiter = input.charAt(pos);
            pos++;
            if (delimiter == ']') {
                break;
            }
            if (delimiter != ',') {
                throw new LexerException("Expected ',' or ']' after parameter " + values.size()
                        + " at position " + (pos - 1) + ", found '" + delimiter + "'.");
            }
            pos = skipWhitespace(input, pos);
            if (pos < len && input.charAt(pos) == ']') {
                throw new LexerException("Trailing comma before ']' is not allowed at position " + pos + ".");
            }
        }

        validateTrailing(input, pos);
        return PositionalArguments.resolve(command, values);
    }

    private static ParseToken parsePositionalValue(String input, int pos, int index) {
        if (input.charAt(pos) == '*') {
            return new ParseToken(CommandParamValue.ofString("*"), pos + 1);
        }
        return parseValue(input, pos, "parameter " + index, true);
    }

    private static boolean isDelimiter(char ch) {
        return ch == ',' || ch == ']';
    }

    private static boolean isBlankText(CommandParamValue value) {
        return value.getType() == ParamType.STRING && value.getRawValue().isBlank();
    }

    private static ParseToken parseValue(String input, int pos, String key, boolean allowArraysAndBooleans) {
        char ch = input.charAt(pos);
        if (ch == '"') {
            return parseStringLiteral(input, pos, key);
        }
        if (ch == '[') {
            if (!allowArraysAndBooleans) {
                throw new LexerException("Nested arrays are not allowed inside '" + key + "'.");
            }
            return parseArrayLiteral(input, pos, key);
        }
        if (isIntegerStart(input, pos)) {
            return parseIntegerLiteral(input, pos, key);
        }
        if (allowArraysAndBooleans && isAsciiLetter(ch)) {
            return parseBooleanLiteral(input, pos, key);
        }
        throw new LexerException(
                "Invalid value for '" + key + "' at position " + pos
                        + ". Use \"text\" for strings, 123 for integers, true/false for booleans, or [...] for arrays.");
    }

    private static ParseToken parseStringLiteral(String input, int startPos, String key) {
        int pos = startPos + 1; // consume opening '"'
        int len = input.length();
        StringBuilder value = new StringBuilder();
        while (pos < len) {
            char current = input.charAt(pos);
            if (current == '\\') {
                if (pos + 1 >= len) {
                    throw new LexerException("Trailing escape '\\' in unclosed string for '" + key + "'.");
                }
                value.append(decodeEscape(input.charAt(pos + 1)));
                pos += 2;
            } else if (current == '"') {
                return new ParseToken(CommandParamValue.ofString(value.toString()), pos + 1);
            } else {
                value.append(current);
                pos++;
            }
        }
        throw new LexerException("Unclosed string literal for parameter '" + key + "'.");
    }

    private static ParseToken parseIntegerLiteral(String input, int startPos, String key) {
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
            throw new LexerException("Invalid integer value for parameter '" + key + "' at position " + startPos + ".");
        }
        if (pos < len) {
            char next = input.charAt(pos);
            if (next == '.' || isIdentifierChar(next)) {
                throw new LexerException(
                        "Invalid integer literal for '" + key + "' near position " + pos
                                + " (decimals or letters are not allowed).");
            }
        }
        return new ParseToken(CommandParamValue.ofInteger(input.substring(startPos, pos)), pos);
    }

    private static ParseToken parseBooleanLiteral(String input, int startPos, String key) {
        int pos = startPos;
        int len = input.length();
        while (pos < len && isAsciiLetter(input.charAt(pos))) {
            pos++;
        }
        if (pos < len && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '_')) {
            throw new LexerException(
                    "Invalid unquoted value for '" + key + "' at position " + startPos
                            + ". Strings must be enclosed in double quotes \"...\".");
        }
        String word = input.substring(startPos, pos).toLowerCase(Locale.ROOT);
        if ("true".equals(word) || "false".equals(word)) {
            return new ParseToken(CommandParamValue.ofBoolean(word), pos);
        }
        throw new LexerException(
                "Invalid unquoted token '" + input.substring(startPos, pos) + "' for '" + key
                        + "'. Strings must be enclosed in double quotes \"...\"; unquoted values may only be integers or true/false.");
    }

    private static ParseToken parseArrayLiteral(String input, int startPos, String key) {
        int pos = skipWhitespace(input, startPos + 1); // consume '['
        int len = input.length();

        if (pos < len && input.charAt(pos) == ']') {
            return new ParseToken(CommandParamValue.emptyArray(), pos + 1);
        }

        List<String> items = new ArrayList<>();
        ParamType elementType = null;

        while (true) {
            pos = skipWhitespace(input, pos);
            if (pos >= len) {
                throw new LexerException("Unclosed array '[' for parameter '" + key + "'.");
            }
            ParseToken itemToken = parseValue(input, pos, key, false);
            ParamType currentType = itemToken.value().getType();
            if (currentType != ParamType.INTEGER && currentType != ParamType.STRING) {
                throw new LexerException("Array '" + key + "' supports only integers or quoted strings.");
            }
            if (elementType == null) {
                elementType = currentType;
            } else if (elementType != currentType) {
                throw new LexerException(
                        "Array '" + key + "' cannot mix types: expected all "
                                + (elementType == ParamType.INTEGER ? "integers" : "quoted strings") + ".");
            }

            items.add(itemToken.value().getRawValue());
            pos = skipWhitespace(input, itemToken.nextPos());
            if (pos >= len) {
                throw new LexerException("Expected ',' or ']' inside array '" + key + "'.");
            }

            char delimiter = input.charAt(pos);
            if (delimiter == ']') {
                pos++; // consume ']'
                break;
            }
            if (delimiter == ',') {
                pos++; // consume ','
                pos = skipWhitespace(input, pos);
                if (pos < len && input.charAt(pos) == ']') {
                    throw new LexerException("Trailing comma inside array '" + key + "' is not allowed.");
                }
                continue;
            }
            throw new LexerException("Expected ',' or ']' inside array '" + key + "' at position " + pos + ".");
        }

        CommandParamValue arrayValue = elementType == ParamType.INTEGER
                ? CommandParamValue.ofIntArray(items)
                : CommandParamValue.ofStringArray(items);
        return new ParseToken(arrayValue, pos);
    }

    private static void validateTrailing(String input, int startPos) {
        int pos = skipWhitespace(input, startPos);
        if (pos < input.length() && input.charAt(pos) == ';') {
            pos++;
            pos = skipWhitespace(input, pos);
        }
        if (pos < input.length()) {
            throw new LexerException(
                    "Unexpected trailing characters after ']': '" + input.substring(pos) + "'.");
        }
    }

    private static int skipWhitespace(String input, int pos) {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
        return pos;
    }

    private static boolean isAsciiLetter(char ch) {
        return (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z');
    }

    private static boolean isIdentifierStart(char ch) {
        return isAsciiLetter(ch);
    }

    private static boolean isIdentifierChar(char ch) {
        return isAsciiLetter(ch) || (ch >= '0' && ch <= '9') || ch == '_';
    }

    private static boolean isIntegerStart(String input, int pos) {
        char ch = input.charAt(pos);
        if (Character.isDigit(ch)) {
            return true;
        }
        return ch == '-' && pos + 1 < input.length() && Character.isDigit(input.charAt(pos + 1));
    }

    private static char decodeEscape(char escaped) {
        return switch (escaped) {
            case '"' -> '"';
            case '\\' -> '\\';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            default -> escaped;
        };
    }

    private record ParseToken(CommandParamValue value, int nextPos) {
    }
}
