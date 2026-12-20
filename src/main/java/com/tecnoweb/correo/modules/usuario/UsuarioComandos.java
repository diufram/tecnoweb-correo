package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class UsuarioComandos implements ModuloDeComandos {
    private final UsuarioControlador controlador;

    public UsuarioComandos(UsuarioControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_USUARIO[rol?:string, activo?:boolean, categoria_id?:int, prioridad_codigo?:string, "
                        + "buscar?:string, pagina?:int, limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_USUARIO")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_USUARIO[ci:string]")
                .ejecuta(controlador::ver);
        registrador.comando("INSERT_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("INSERT_USUARIO[ci:string, nombre:string, apellido:string, correo:string, rol:string, "
                        + "categoria_ids?:List<int>, prioridad_codigos?:List<string>]")
                .ejecuta(controlador::insertar);
        registrador.comando("UPDATE_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("UPDATE_USUARIO[ci:string, nombre?:string, apellido?:string, correo?:string, rol?:string, "
                        + "activo?:boolean, reiniciar_contrasenia?:boolean, categoria_ids?:List<int>, "
                        + "prioridad_codigos?:List<string>]")
                .ejecuta(controlador::actualizar);
        registrador.comando("DELETE_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("DELETE_USUARIO[ci:string]")
                .ejecuta(controlador::desactivar);
        registrador.comando("LIST_ROL")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_ROL[]")
                .ejecuta(controlador::listarRoles);
    }
}
