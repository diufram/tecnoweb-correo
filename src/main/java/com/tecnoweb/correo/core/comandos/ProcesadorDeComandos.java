package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.comandos.RegistradorDeComandos.ComandoRegistrado;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;

public class ProcesadorDeComandos {
    private final RegistradorDeComandos registrador;
    private final UsuarioRepositorio usuarios;
    private final GeneradorDeAyuda ayuda;

    public ProcesadorDeComandos(RegistradorDeComandos registrador, UsuarioRepositorio usuarios) {
        this.registrador = registrador;
        this.usuarios = usuarios;
        this.ayuda = new GeneradorDeAyuda(registrador);
    }

    public Respuesta procesar(String asunto, String correoRemitente) {
        ComandoLeido leido = AnalizadorLexico.leer(asunto);
        if (GeneradorDeAyuda.NOMBRE_COMANDO.equalsIgnoreCase(leido.nombre())) {
            return ayuda.generar();
        }
        ComandoRegistrado comando = registrador.buscar(leido.nombre());
        verificarRol(comando, correoRemitente);
        return comando.accion().ejecutar(leido, correoRemitente);
    }

    private void verificarRol(ComandoRegistrado comando, String correoRemitente) {
        if (comando.publico()) {
            return;
        }
        boolean permitido = usuarios.buscarPorCorreo(correoRemitente)
                .map(usuario -> comando.permite(usuario.getRol().getNombre()))
                .orElse(false);
        if (!permitido) {
            throw new ErrorPermiso();
        }
    }
}
