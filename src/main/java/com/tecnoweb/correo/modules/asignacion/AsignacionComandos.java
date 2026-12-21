package com.tecnoweb.correo.modules.asignacion;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class AsignacionComandos implements ModuloDeComandos {
    private final AsignacionControlador controlador;

    public AsignacionComandos(AsignacionControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_ASIGNACION")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_ASIGNACION[ticket_codigo?:string, estado?:string, tipo_origen?:string, pagina?:int, "
                        + "limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_ASIGNACION")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_ASIGNACION[id:int]")
                .ejecuta(controlador::ver);
        registrador.comando("INSERT_ASIGNACION")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("INSERT_ASIGNACION[ticket_codigo:string, tecnico_ci:string, motivo?:string] "
                        + "(el director asigna; el técnico solicita y el motivo es obligatorio)")
                .ejecuta(controlador::insertar);
        registrador.comando("UPDATE_ASIGNACION")
                .roles(RolSistema.DIRECTOR)
                .uso("UPDATE_ASIGNACION[id:int, estado:string, motivo_resolucion?:string]")
                .ejecuta(controlador::actualizar);
    }
}
