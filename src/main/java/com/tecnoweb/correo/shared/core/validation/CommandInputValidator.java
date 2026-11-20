package com.tecnoweb.correo.shared.core.validation;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.CommandParamValue;
import com.tecnoweb.correo.shared.core.dto.ParamType;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shared validation, typed parameter extraction, and formatting helpers for
 * mail commands and services.
 */
public final class CommandInputValidator {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private CommandInputValidator() {
    }

    public static ResponseDTO errorResponse(String message) {
        return new ResponseDTO("Validation Error", null, message);
    }

    public static void rejectUnknownKeys(CommandDTO command, Set<String> allowedKeys, String signatureHint) {
        for (String key : command.getKeys()) {
            if (!allowedKeys.contains(key)) {
                throw new IllegalArgumentException(
                        "Unknown parameter '" + key + "'. Expected format: " + signatureHint);
            }
        }
    }

    public static String requireString(CommandDTO command, String key, int maxLength, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            throw new IllegalArgumentException(
                    "Missing required parameter '" + key + "'. Expected format: " + signatureHint);
        }
        if (param.getType() != ParamType.STRING) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a quoted string (\"...\"), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return validateText(param.getRawValue(), key, maxLength);
    }

    public static String requireEmail(CommandDTO command, String key, int maxLength, String signatureHint) {
        String email = requireString(command, key, maxLength, signatureHint);
        int atIndex = email.indexOf('@');
        int dotAfterAt = atIndex > 0 ? email.indexOf('.', atIndex + 2) : -1;
        if (atIndex <= 0 || dotAfterAt <= atIndex + 1 || dotAfterAt == email.length() - 1 || email.contains(" ")) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a valid email address: '" + email
                            + "'. Expected format: " + signatureHint);
        }
        return email;
    }

    public static String optionalString(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            return null;
        }
        if (param.getType() != ParamType.STRING) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a quoted string (\"...\"), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return normalizeOptionalText(param.getRawValue());
    }

    /** Optional date parameter written as a quoted {@code "yyyy-MM-dd"} string; {@code null} when absent. */
    public static LocalDate optionalDate(CommandDTO command, String key, String signatureHint) {
        String raw = optionalString(command, key, signatureHint);
        if (raw == null) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a date \"yyyy-MM-dd\", received '" + raw
                            + "'. Expected format: " + signatureHint);
        }
    }

    public static long requirePositiveLong(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            throw new IllegalArgumentException(
                    "Missing required parameter '" + key + "'. Expected format: " + signatureHint);
        }
        if (param.getType() != ParamType.INTEGER) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted integer (int), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return parsePositiveLong(param.getRawValue(), key);
    }

    public static Long optionalPositiveLong(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            return null;
        }
        if (param.getType() != ParamType.INTEGER) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted integer (int), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return parsePositiveLong(param.getRawValue(), key);
    }

    public static int requirePositiveInt(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            throw new IllegalArgumentException(
                    "Missing required parameter '" + key + "'. Expected format: " + signatureHint);
        }
        if (param.getType() != ParamType.INTEGER) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted integer (int), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return parsePositiveInt(param.getRawValue(), key);
    }

    public static int optionalPositiveInt(
            CommandDTO command,
            String key,
            int defaultValue,
            int maxValue,
            String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            return defaultValue;
        }
        if (param.getType() != ParamType.INTEGER) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted integer (int), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        int value = parsePositiveInt(param.getRawValue(), key);
        if (value > maxValue) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' cannot exceed " + maxValue + ". Expected format: " + signatureHint);
        }
        return value;
    }

    public static boolean requireBoolean(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            throw new IllegalArgumentException(
                    "Missing required parameter '" + key + "'. Expected format: " + signatureHint);
        }
        if (param.getType() != ParamType.BOOLEAN) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted boolean (true or false), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return Boolean.parseBoolean(param.getRawValue());
    }

    public static boolean requireBooleanAlias(
            CommandDTO command,
            String primaryKey,
            String aliasKey,
            String signatureHint) {
        if (command.hasParam(primaryKey) && command.hasParam(aliasKey)) {
            throw new IllegalArgumentException(
                    "Do not provide both '" + primaryKey + "' and '" + aliasKey + "'. Expected format: "
                            + signatureHint);
        }
        if (command.hasParam(aliasKey)) {
            return requireBoolean(command, aliasKey, signatureHint);
        }
        return requireBoolean(command, primaryKey, signatureHint);
    }

    public static Boolean optionalBoolean(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            return null;
        }
        if (param.getType() != ParamType.BOOLEAN) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an unquoted boolean (true or false), received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return Boolean.parseBoolean(param.getRawValue());
    }

    public static Boolean optionalBooleanAlias(
            CommandDTO command,
            String primaryKey,
            String aliasKey,
            String signatureHint) {
        if (command.hasParam(primaryKey) && command.hasParam(aliasKey)) {
            throw new IllegalArgumentException(
                    "Do not provide both '" + primaryKey + "' and '" + aliasKey + "'. Expected format: "
                            + signatureHint);
        }
        if (command.hasParam(aliasKey)) {
            return optionalBoolean(command, aliasKey, signatureHint);
        }
        return optionalBoolean(command, primaryKey, signatureHint);
    }

    public static List<Long> requirePositiveLongListAlias(
            CommandDTO command,
            String primaryKey,
            String aliasKey,
            String signatureHint) {
        if (command.hasParam(primaryKey) && command.hasParam(aliasKey)) {
            throw new IllegalArgumentException(
                    "Do not provide both '" + primaryKey + "' and '" + aliasKey + "'. Expected format: "
                            + signatureHint);
        }
        String effectiveKey = command.hasParam(aliasKey) ? aliasKey : primaryKey;
        CommandParamValue param = command.getParam(effectiveKey);
        if (param == null) {
            throw new IllegalArgumentException(
                    "Missing required parameter '" + primaryKey + "'. Expected format: " + signatureHint);
        }
        if (param.getType() != ParamType.INT_ARRAY) {
            throw new IllegalArgumentException(
                    "Parameter '" + effectiveKey + "' must be a non-empty integer array [1,2,...], received "
                            + param.getType() + ". Expected format: " + signatureHint);
        }
        List<Long> values = new ArrayList<>(param.getListValues().size());
        for (String item : param.getListValues()) {
            values.add(parsePositiveLong(item, effectiveKey));
        }
        return values;
    }

    public static List<Long> optionalPositiveLongList(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null) {
            return List.of();
        }
        if (param.getType() == ParamType.EMPTY_ARRAY) {
            return List.of();
        }
        if (param.getType() != ParamType.INT_ARRAY) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be an integer array [1,2,...], received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        List<Long> values = new ArrayList<>(param.getListValues().size());
        for (String item : param.getListValues()) {
            values.add(parsePositiveLong(item, key));
        }
        return values;
    }

    public static List<Long> optionalPositiveLongListAlias(
            CommandDTO command,
            String primaryKey,
            String aliasKey,
            String signatureHint) {
        if (command.hasParam(primaryKey) && command.hasParam(aliasKey)) {
            throw new IllegalArgumentException(
                    "Do not provide both '" + primaryKey + "' and '" + aliasKey + "'. Expected format: "
                            + signatureHint);
        }
        if (command.hasParam(aliasKey)) {
            return optionalPositiveLongList(command, aliasKey, signatureHint);
        }
        return optionalPositiveLongList(command, primaryKey, signatureHint);
    }

    public static List<String> optionalStringList(CommandDTO command, String key, String signatureHint) {
        CommandParamValue param = command.getParam(key);
        if (param == null || param.getType() == ParamType.EMPTY_ARRAY) {
            return List.of();
        }
        if (param.getType() != ParamType.STRING_ARRAY) {
            throw new IllegalArgumentException(
                    "Parameter '" + key + "' must be a string array [\"a\",\"b\"], received " + param.getType()
                            + ". Expected format: " + signatureHint);
        }
        return param.getListValues();
    }

    /**
     * Parses optional list filters:
     * {@code LIST_*[]} -> active only,
     * {@code activo=true|false} -> active/inactive,
     * {@code todos=true} or {@code filtro="todos"} -> all records.
     */
    public static Boolean parseActiveFilter(CommandDTO command, String signatureHint) {
        rejectUnknownKeys(command, Set.of("activo", "todos", "filtro"), signatureHint);

        if (command.getParameterCount() == 0) {
            return Boolean.TRUE;
        }

        Boolean todos = optionalBoolean(command, "todos", signatureHint);
        if (Boolean.TRUE.equals(todos)) {
            return null;
        }

        String filtro = optionalString(command, "filtro", signatureHint);
        if (filtro != null) {
            String normalized = filtro.trim().toLowerCase(Locale.ROOT);
            if ("todos".equals(normalized) || "all".equals(normalized)) {
                return null;
            }
            if ("activos".equals(normalized) || "active".equals(normalized)) {
                return Boolean.TRUE;
            }
            if ("inactivos".equals(normalized) || "inactive".equals(normalized)) {
                return Boolean.FALSE;
            }
            throw new IllegalArgumentException(
                    "Invalid 'filtro' value '" + filtro + "'. Expected format: " + signatureHint);
        }

        Boolean activo = optionalBoolean(command, "activo", signatureHint);
        if (activo != null) {
            return activo;
        }

        return Boolean.TRUE;
    }

    public static void requirePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0L) {
            throw new IllegalArgumentException("Field '" + fieldName + "' is required and must be greater than 0.");
        }
    }

    public static long parsePositiveLong(String rawValue, String fieldName) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException(
                    "Parameter '" + fieldName + "' is required and must be a positive integer.");
        }
        try {
            long value = Long.parseLong(rawValue.trim());
            if (value <= 0L) {
                throw new IllegalArgumentException("Parameter '" + fieldName + "' must be greater than 0.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Parameter '" + fieldName + "' must be a valid integer (Long): '" + rawValue + "'.");
        }
    }

    public static int parsePositiveInt(String rawValue, String fieldName) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException(
                    "Parameter '" + fieldName + "' is required and must be a positive integer.");
        }
        try {
            int value = Integer.parseInt(rawValue.trim());
            if (value <= 0) {
                throw new IllegalArgumentException("Parameter '" + fieldName + "' must be greater than 0.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Parameter '" + fieldName + "' must be a valid integer (Integer): '" + rawValue + "'.");
        }
    }

    private static String validateText(String rawValue, String fieldName, int maxLength) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException("Parameter '" + fieldName + "' cannot be empty.");
        }
        String trimmed = rawValue.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Parameter '" + fieldName + "' exceeds maximum length of " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String normalizeOptionalText(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        return rawValue.trim();
    }

    public static String formatTimestamp(LocalDateTime value) {
        return value == null ? "" : TIMESTAMP_FORMATTER.format(value);
    }

    public static String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
