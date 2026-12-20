package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.errores.CodigoError;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public record Comando(String nombre, Map<String, Object> parametros) {
    private static final String CUERPO_SIN_VERIFICAR = "-";

    public Comando {
        parametros = Collections.unmodifiableMap(new LinkedHashMap<>(parametros));
    }

    public static Comando desde(String asunto, String cuerpo) {
        return AnalizadorLexico.leer(asunto, cuerpo);
    }

    public static boolean tieneFormato(String asunto) {
        try {
            desde(asunto, CUERPO_SIN_VERIFICAR);
            return true;
        } catch (ErrorComando ex) {
            return false;
        }
    }

    @Override
    public Map<String, Object> parametros() {
        return parametros;
    }

    public Object valor(String clave) {
        return parametros.get(clave);
    }

    public void verificarParametros(String... definidos) {
        Set<String> permitidos = Set.of(definidos);
        List<String> desconocidos = parametros.keySet().stream().filter(clave -> !permitidos.contains(clave)).toList();
        if (desconocidos.isEmpty()) {
            return;
        }
        if (definidos.length == 0) {
            throw new ErrorComando(CodigoError.E05, "El comando " + nombre + " no recibe parámetros.");
        }
        throw new ErrorComando(CodigoError.E05, "El parámetro " + desconocidos.stream().map(clave -> "'" + clave + "'")
                .collect(Collectors.joining(", ")) + " no existe en el comando " + nombre
                + ". Parámetros disponibles: " + String.join(", ", definidos) + ".");
    }
}
