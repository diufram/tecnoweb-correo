package com.tecnoweb.correo.modules.categoria;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class CategoriaComandos implements ModuloDeComandos {
    private final CategoriaControlador controlador;

    public CategoriaComandos(CategoriaControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_CATEGORIA")
                .publico()
                .uso("LIST_CATEGORIA[activo?:boolean, buscar?:string, pagina?:int, limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_CATEGORIA")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_CATEGORIA[id:int]")
                .ejecuta(controlador::ver);
        registrador.comando("INSERT_CATEGORIA")
                .roles(RolSistema.DIRECTOR)
                .uso("INSERT_CATEGORIA[nombre:string, descripcion:string]")
                .ejecuta(controlador::insertar);
        registrador.comando("UPDATE_CATEGORIA")
                .roles(RolSistema.DIRECTOR)
                .uso("UPDATE_CATEGORIA[id:int, nombre?:string, descripcion?:string, activo?:boolean]")
                .ejecuta(controlador::actualizar);
        registrador.comando("DELETE_CATEGORIA")
                .roles(RolSistema.DIRECTOR)
                .uso("DELETE_CATEGORIA[id:int]")
                .ejecuta(controlador::desactivar);
    }
}
