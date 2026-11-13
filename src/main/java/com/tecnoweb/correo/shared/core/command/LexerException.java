package com.tecnoweb.correo.shared.core.command;

/**
 * Thrown when a mail subject violates the expected lexical syntax {@code COMMAND["p1","p2",...]}.
 */
public class LexerException extends IllegalArgumentException {

    public LexerException(String message) {
        super(message);
    }
}

