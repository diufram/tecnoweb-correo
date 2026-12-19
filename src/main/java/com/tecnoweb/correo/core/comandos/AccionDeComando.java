package com.tecnoweb.correo.core.comandos;

@FunctionalInterface
public interface AccionDeComando {
    Respuesta ejecutar(ComandoLeido comando, String correoRemitente);
}
