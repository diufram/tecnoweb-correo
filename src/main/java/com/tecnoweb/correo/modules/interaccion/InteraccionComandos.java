package com.tecnoweb.correo.modules.interaccion;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class InteraccionComandos implements ModuloDeComandos {
    private final InteraccionControlador controlador;

    public InteraccionComandos(InteraccionControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("CREATE_INTERACCION")
                .roles(RolSistema.DOCENTE, RolSistema.ESTUDIANTE, RolSistema.VISITANTE)
                .uso("CREATE_INTERACCION[mensaje:string]")
                .ejecuta(controlador::crear);
        registrador.comando("VIEW_INTERACCION")
                .roles(RolSistema.DOCENTE, RolSistema.ESTUDIANTE, RolSistema.VISITANTE)
                .uso("VIEW_INTERACCION[]")
                .ejecuta(controlador::ver);
    }
}
