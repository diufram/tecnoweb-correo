package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class AuditoriaComandos implements ModuloDeComandos {
    private final AuditoriaControlador controlador;

    public AuditoriaComandos(AuditoriaControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_AUDITORIA_BOT")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_AUDITORIA_BOT[estado?:string, usuario_ci?:string, desde?:fecha, hasta?:fecha, "
                        + "pagina?:int, limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_AUDITORIA_BOT")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_AUDITORIA_BOT[id:int]")
                .ejecuta(controlador::ver);
    }
}
