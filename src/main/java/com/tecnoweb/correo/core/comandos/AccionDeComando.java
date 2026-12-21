package com.tecnoweb.correo.core.comandos;

@FunctionalInterface
public interface AccionDeComando {
    Respuesta ejecutar(Comando comando, String correoRemitente);
}
