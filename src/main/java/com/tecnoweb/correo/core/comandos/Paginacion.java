package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.validacion.Validador;

/** Los parámetros {@code pagina} (por defecto 1) y {@code limite} (por defecto 20, máximo 100) de todo LIST. */
public record Paginacion(int pagina, int limite) {
    public static final int LIMITE_POR_DEFECTO = 20;
    public static final int LIMITE_MAXIMO = 100;

    /** Lee y valida los dos parámetros; el error, si hay, lo lanza el {@code verificar()} del validador. */
    public static Paginacion desde(Validador validador) {
        Long pagina = validador.campo("pagina").numero().minimo(1).valor();
        Long limite = validador.campo("limite").numero().minimo(1).maximo(LIMITE_MAXIMO).valor();
        return new Paginacion(pagina == null ? 1 : pagina.intValue(),
                limite == null ? LIMITE_POR_DEFECTO : limite.intValue());
    }

    public int desplazamiento() {
        return (pagina - 1) * limite;
    }
}
