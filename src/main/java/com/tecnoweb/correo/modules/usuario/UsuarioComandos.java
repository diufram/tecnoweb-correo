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
        registrador.comando("REGISTRAR_SOLICITANTE")
                .publico()
                .uso("REGISTRAR_SOLICITANTE[rol_codigo: texto, ci: texto, nombre: texto, apellido: texto, contrasenia: texto]")
                .ejecuta(controlador::registrarSolicitante);
        registrador.comando("REGISTRAR_TECNICO")
                .roles(RolSistema.DIRECTOR)
                .uso("REGISTRAR_TECNICO[ci: texto, nombre: texto, apellido: texto, correo: correo, contrasenia: texto]")
                .ejecuta(controlador::registrarTecnico);
        registrador.comando("LISTAR_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("LISTAR_USUARIO[*]")
                .ejecuta(controlador::listar);
        registrador.comando("MOSTRAR_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("MOSTRAR_USUARIO[ci: texto]")
                .ejecuta(controlador::mostrar);
        registrador.comando("ACTUALIZAR_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("ACTUALIZAR_USUARIO[ci: texto, nombre?: texto, apellido?: texto, correo?: correo, "
                        + "contrasenia?: texto, activo?: booleano]")
                .ejecuta(controlador::actualizar);
        registrador.comando("DESACTIVAR_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("DESACTIVAR_USUARIO[ci: texto]")
                .ejecuta(controlador::desactivar);
        registrador.comando("LISTAR_ROL")
                .roles(RolSistema.DIRECTOR)
                .uso("LISTAR_ROL[*]")
                .ejecuta(controlador::listarRoles);
    }
}
