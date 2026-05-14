package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;

public class CommandParser {

    private final Lexer lexer;

    public CommandParser() {
        this.lexer = new Lexer();
    }

    public CommandDTO parse(String subject) {
        return lexer.analizarMensaje(subject == null ? "" : subject.trim());
    }
}
