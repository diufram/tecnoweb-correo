package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.dato.CommandDTO;
import com.tecnoweb.correo.help.Lexer;

public class CommandParser {

    private final Lexer lexer;

    public CommandParser() {
        this.lexer = new Lexer();
    }

    public CommandDTO parse(String subject) {
        return lexer.analizarMensaje(subject == null ? "" : subject.trim());
    }
}
