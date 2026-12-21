package com.tecnoweb.correo.core.database;

import java.util.ArrayList;
import java.util.List;

/** Arma el WHERE de una consulta con los filtros que llegaron, sin concatenar valores en el SQL. */
public final class Filtros {
    private final List<String> condiciones = new ArrayList<>();
    private final List<Object> parametros = new ArrayList<>();

    public Filtros agregar(String condicion, Object... valores) {
        condiciones.add(condicion);
        parametros.addAll(List.of(valores));
        return this;
    }

    /** Agrega la condición solo si llegó el valor. */
    public Filtros siHay(Object valor, String condicion, Object... valores) {
        return valor == null ? this : agregar(condicion, valores);
    }

    /** Búsqueda de texto sin distinguir mayúsculas en las columnas dadas (el texto se escapa para LIKE). */
    public Filtros buscar(String texto, String... columnas) {
        if (texto == null) {
            return this;
        }
        String patron = "%" + texto.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        List<String> comparaciones = new ArrayList<>();
        Object[] valores = new Object[columnas.length];
        for (int i = 0; i < columnas.length; i++) {
            comparaciones.add("LOWER(" + columnas[i] + ") LIKE ?");
            valores[i] = patron;
        }
        return agregar("(" + String.join(" OR ", comparaciones) + ")", valores);
    }

    public String donde() {
        return condiciones.isEmpty() ? "" : " WHERE " + String.join(" AND ", condiciones);
    }

    public Object[] parametros() {
        return parametros.toArray();
    }

    public Object[] parametrosCon(Object... extra) {
        List<Object> todos = new ArrayList<>(parametros);
        todos.addAll(List.of(extra));
        return todos.toArray();
    }
}
