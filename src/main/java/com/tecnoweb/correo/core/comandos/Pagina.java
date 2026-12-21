package com.tecnoweb.correo.core.comandos;

import java.util.List;

/** Una página de resultados de un LIST, con el total para poder decir "Página 1 de 4, 73 registros". */
public record Pagina<T>(List<T> registros, long total, int pagina, int limite) {
    public long totalPaginas() {
        return Math.max(1, (total + limite - 1) / limite);
    }

    public String titulo(String base) {
        return base + " (Página " + pagina + " de " + totalPaginas() + ", " + total + " registros)";
    }
}
