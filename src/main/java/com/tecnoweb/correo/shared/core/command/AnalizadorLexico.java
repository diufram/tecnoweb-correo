package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;

public class AnalizadorLexico {

    private final Lexer lexer;

    public AnalizadorLexico() {
        this.lexer = new Lexer();
    }

    public CommandDTO sintaxisComando(String texto) {
        return lexer.analizarMensaje(texto);
    }

    public CommandDTO crear(String data) {
        return sintaxisComando(data);
    }

    public CommandDTO modificar(String data) {
        return sintaxisComando(data);
    }

    public CommandDTO desactivar(String data) {
        return sintaxisComando(data);
    }

    public CommandDTO listarUsuarios(String data) {
        return sintaxisComando(data);
    }

    public CommandDTO listarProductos(String data) {
        return sintaxisComando(data);
    }
}
