package com.tecnoweb.correo.modules.faq;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class FaqComandos implements ModuloDeComandos {
    private final FaqControlador controlador;

    public FaqComandos(FaqControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_FAQ")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_FAQ[activo?:boolean, buscar?:string, pagina?:int, limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_FAQ")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_FAQ[id:int]")
                .ejecuta(controlador::ver);
        registrador.comando("INSERT_FAQ")
                .roles(RolSistema.DIRECTOR)
                .uso("INSERT_FAQ[pregunta:string, respuesta:string]")
                .ejecuta(controlador::insertar);
        registrador.comando("UPDATE_FAQ")
                .roles(RolSistema.DIRECTOR)
                .uso("UPDATE_FAQ[id:int, pregunta?:string, respuesta?:string, activo?:boolean]")
                .ejecuta(controlador::actualizar);
        registrador.comando("DELETE_FAQ")
                .roles(RolSistema.DIRECTOR)
                .uso("DELETE_FAQ[id:int]")
                .ejecuta(controlador::desactivar);
    }
}
