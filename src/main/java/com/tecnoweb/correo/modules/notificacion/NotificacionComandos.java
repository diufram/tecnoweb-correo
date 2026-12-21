package com.tecnoweb.correo.modules.notificacion;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class NotificacionComandos implements ModuloDeComandos {
    private final NotificacionControlador controlador;

    public NotificacionComandos(NotificacionControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_NOTIFICACION")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_NOTIFICACION[leida?:boolean, tipo?:string, pagina?:int, limite?:int] "
                        + "(marca como leídas las que muestra)")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_NOTIFICACION")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_NOTIFICACION[id:int] (la marca como leída)")
                .ejecuta(controlador::ver);
    }
}
