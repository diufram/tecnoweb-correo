package com.tecnoweb.correo.core.comandos;

/**
 * Thrown when a mail subject violates the expected lexical syntax {@code COMMAND["p1","p2",...]}.
 */
public class ErrorLexico extends IllegalArgumentException {

    public ErrorLexico(String message) {
        super(message);
    }
}

