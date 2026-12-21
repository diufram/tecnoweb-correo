package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.comandos.RegistradorDeComandos.ComandoRegistrado;
import com.tecnoweb.correo.core.models.Usuario;

public class ProcesadorDeComandos {
    private final RegistradorDeComandos registrador;
    private final GeneradorDeAyuda ayuda;

    public ProcesadorDeComandos(RegistradorDeComandos registrador) {
        this.registrador = registrador;
        this.ayuda = new GeneradorDeAyuda(registrador);
    }

    public Respuesta procesar(String asunto, String cuerpo, String correoRemitente) {
        return procesar(asunto, cuerpo, correoRemitente, new ContextoDeCorreo(cuerpo, null, null));
    }

    /** Ejecuta el comando dejando disponible el contexto del correo (cuerpo, adjuntos) para las acciones que lo piden. */
    public Respuesta procesar(String asunto, String cuerpo, String correoRemitente, ContextoDeCorreo contexto) {
        ContextoDeCorreo.fijar(contexto);
        try {
            return ejecutar(asunto, cuerpo, correoRemitente);
        } finally {
            ContextoDeCorreo.limpiar();
        }
    }

    private Respuesta ejecutar(String asunto, String cuerpo, String correoRemitente) {
        Comando comando = Comando.desde(asunto, cuerpo);
        if (GeneradorDeAyuda.NOMBRE_COMANDO.equalsIgnoreCase(comando.nombre())) {
            comando.verificarParametros();
            return ayuda.generar();
        }
        ComandoRegistrado registrado = registrador.buscar(comando.nombre());
        verificarRol(registrado, correoRemitente);
        return registrado.accion().ejecutar(comando, correoRemitente);
    }

    private void verificarRol(ComandoRegistrado comando, String correoRemitente) {
        if (comando.publico()) {
            return;
        }
        boolean permitido = Usuario.buscarPorCorreo(correoRemitente)
                .filter(Usuario::isActivo)
                .map(usuario -> comando.permite(usuario.getRol()))
                .orElse(false);
        if (!permitido) {
            throw new ErrorPermiso();
        }
    }
}
