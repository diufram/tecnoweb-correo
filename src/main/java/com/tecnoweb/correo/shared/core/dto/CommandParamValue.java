package com.tecnoweb.correo.shared.core.dto;

import java.util.Collections;
import java.util.List;

/**
 * Typed parameter value parsed from a {@code key=value} mail command argument.
 */
public final class CommandParamValue {

    private final ParamType type;
    private final String rawValue;
    private final List<String> listValues;

    private CommandParamValue(ParamType type, String rawValue, List<String> listValues) {
        this.type = type;
        this.rawValue = rawValue;
        this.listValues = listValues == null ? List.of() : Collections.unmodifiableList(List.copyOf(listValues));
    }

    public static CommandParamValue ofString(String value) {
        return new CommandParamValue(ParamType.STRING, value == null ? "" : value, List.of());
    }

    public static CommandParamValue ofInteger(String value) {
        return new CommandParamValue(ParamType.INTEGER, value, List.of());
    }

    public static CommandParamValue ofBoolean(String value) {
        return new CommandParamValue(ParamType.BOOLEAN, value, List.of());
    }

    public static CommandParamValue ofIntArray(List<String> values) {
        return new CommandParamValue(ParamType.INT_ARRAY, null, values);
    }

    public static CommandParamValue ofStringArray(List<String> values) {
        return new CommandParamValue(ParamType.STRING_ARRAY, null, values);
    }

    public static CommandParamValue emptyArray() {
        return new CommandParamValue(ParamType.EMPTY_ARRAY, null, List.of());
    }

    public ParamType getType() {
        return type;
    }

    public String getRawValue() {
        return rawValue;
    }

    public List<String> getListValues() {
        return listValues;
    }

    public boolean isArray() {
        return type == ParamType.INT_ARRAY || type == ParamType.STRING_ARRAY || type == ParamType.EMPTY_ARRAY;
    }

    @Override
    public String toString() {
        if (isArray()) {
            return type + ":" + listValues;
        }
        return type + ":" + rawValue;
    }
}

