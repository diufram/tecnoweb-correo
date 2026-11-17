package com.tecnoweb.correo.shared.core.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Data transfer object holding a parsed mail command name and its typed
 * {@code key=value} parameters.
 */
public class CommandDTO {

    private final String command;
    private final Map<String, CommandParamValue> parameters;
    private final String sender;

    public CommandDTO(String command, Map<String, CommandParamValue> parameters) {
        this(command, parameters, null);
    }

    public CommandDTO(String command, Map<String, CommandParamValue> parameters, String sender) {
        this.sender = sender;
        this.command = command == null ? "" : command.trim().toUpperCase(Locale.ROOT);
        Map<String, CommandParamValue> normalized = new LinkedHashMap<>();
        if (parameters != null) {
            parameters.forEach((key, value) -> {
                if (key != null && value != null) {
                    normalized.put(key.trim().toLowerCase(Locale.ROOT), value);
                }
            });
        }
        this.parameters = Collections.unmodifiableMap(normalized);
    }

    public String getCommand() {
        return command;
    }

    public Map<String, CommandParamValue> getParameters() {
        return parameters;
    }

    /** Email of the user who sent the command, or {@code null} when unknown. */
    public String getSender() {
        return sender;
    }

    public CommandDTO withSender(String senderEmail) {
        return new CommandDTO(command, parameters, senderEmail);
    }

    public CommandParamValue getParam(String key) {
        if (key == null) {
            return null;
        }
        return parameters.get(key.trim().toLowerCase(Locale.ROOT));
    }

    public boolean hasParam(String key) {
        return getParam(key) != null;
    }

    public Set<String> getKeys() {
        return parameters.keySet();
    }

    public int getParameterCount() {
        return parameters.size();
    }

    @Override
    public String toString() {
        return command + parameters;
    }
}
