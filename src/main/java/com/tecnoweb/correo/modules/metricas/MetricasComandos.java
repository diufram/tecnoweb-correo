package com.tecnoweb.correo.modules.metricas;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class MetricasComandos implements ModuloDeComandos {
    private static final String FILTROS = "desde?:fecha, hasta?:fecha, categoria_id?:int, prioridad_codigo?:string";

    private final MetricasControlador controlador;

    public MetricasComandos(MetricasControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("VIEW_FRT_USUARIO")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_FRT_USUARIO[usuario_ci?:string, " + FILTROS + "] (sin usuario_ci, el remitente; "
                        + "el técnico solo se consulta a sí mismo)")
                .ejecuta(controlador::verFrtDeUsuario);
        registrador.comando("LIST_FRT_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_FRT_USUARIO[usuario_cis?:List<string>, rol?:string, " + FILTROS + "] "
                        + "(rol: TECNICO o DIRECTOR)")
                .ejecuta(controlador::listarFrtDeUsuarios);
        registrador.comando("VIEW_FRT_GENERAL")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_FRT_GENERAL[" + FILTROS + "]")
                .ejecuta(controlador::verFrtGeneral);
        registrador.comando("VIEW_MTTR_USUARIO")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_MTTR_USUARIO[usuario_ci?:string, " + FILTROS + "] (sin usuario_ci, el remitente; "
                        + "el técnico solo se consulta a sí mismo)")
                .ejecuta(controlador::verMttrDeUsuario);
        registrador.comando("LIST_MTTR_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_MTTR_USUARIO[usuario_cis?:List<string>, rol?:string, " + FILTROS + "] "
                        + "(rol: TECNICO o DIRECTOR)")
                .ejecuta(controlador::listarMttrDeUsuarios);
        registrador.comando("VIEW_MTTR_GENERAL")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_MTTR_GENERAL[" + FILTROS + "]")
                .ejecuta(controlador::verMttrGeneral);
    }
}
