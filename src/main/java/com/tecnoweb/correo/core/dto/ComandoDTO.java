package com.tecnoweb.correo.core.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Data transfer object holding a parsed mail command name and its typed
 * {@code key=value} parameters.
 */
public class ComandoDTO {

    private final String command;
    private final Map<String, ValorParametro> parameters;
    private final String sender;

    public ComandoDTO(String command, Map<String, ValorParametro> parameters) {
        this(command, parameters, null);
    }

    public ComandoDTO(String command, Map<String, ValorParametro> parameters, String sender) {
        this.sender = sender;
        this.command = command == null ? "" : command.trim().toUpperCase(Locale.ROOT);
        Map<String, ValorParametro> normalized = new LinkedHashMap<>();
        if (parameters != null) {
            parameters.forEach((key, value) -> {
                if (key != null && value != null) {
                    normalized.put(key.trim().toLowerCase(Locale.ROOT), value);
                }
            });
        }
        this.parameters = Collections.unmodifiableMap(normalized);
    }

    public String getComando() {
        return command;
    }

    public Map<String, ValorParametro> getParametros() {
        return parameters;
    }

    /** Email of the user who sent the command, or {@code null} when unknown. */
    public String getRemitente() {
        return sender;
    }

    public ComandoDTO conRemitente(String remitente) {
        return new ComandoDTO(command, parameters, remitente);
    }

    public ValorParametro getParametro(String key) {
        if (key == null) {
            return null;
        }
        return parameters.get(key.trim().toLowerCase(Locale.ROOT));
    }

    public boolean tieneParametro(String key) {
        return getParametro(key) != null;
    }

    public Set<String> getClaves() {
        return parameters.keySet();
    }

    public int getCantidadParametros() {
        return parameters.size();
    }

    @Override
    public String toString() {
        return command + parameters;
    }
}
