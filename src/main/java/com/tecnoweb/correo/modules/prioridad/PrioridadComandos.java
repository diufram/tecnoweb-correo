package com.tecnoweb.correo.modules.prioridad;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class PrioridadComandos implements ModuloDeComandos {
    private final PrioridadControlador controlador;

    public PrioridadComandos(PrioridadControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_PRIORIDAD")
                .publico()
                .uso("LIST_PRIORIDAD[activo?:boolean]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_PRIORIDAD")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_PRIORIDAD[codigo:string]")
                .ejecuta(controlador::ver);
        registrador.comando("INSERT_PRIORIDAD")
                .roles(RolSistema.DIRECTOR)
                .uso("INSERT_PRIORIDAD[codigo:string, nombre:string, peso_nivel:int, sla_horas_resolucion:int]")
                .ejecuta(controlador::insertar);
        registrador.comando("UPDATE_PRIORIDAD")
                .roles(RolSistema.DIRECTOR)
                .uso("UPDATE_PRIORIDAD[codigo:string, nombre?:string, peso_nivel?:int, "
                        + "sla_horas_resolucion?:int, activo?:boolean]")
                .ejecuta(controlador::actualizar);
        registrador.comando("DELETE_PRIORIDAD")
                .roles(RolSistema.DIRECTOR)
                .uso("DELETE_PRIORIDAD[codigo:string]")
                .ejecuta(controlador::desactivar);
    }
}
