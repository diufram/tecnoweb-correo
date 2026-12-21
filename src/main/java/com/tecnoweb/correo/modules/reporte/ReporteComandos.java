package com.tecnoweb.correo.modules.reporte;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class ReporteComandos implements ModuloDeComandos {
    private static final String FILTROS = "desde?:fecha, hasta?:fecha, categoria_id?:int, prioridad_codigo?:string";

    private final ReporteControlador controlador;

    public ReporteComandos(ReporteControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_REPORTE_TICKET_USUARIO")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_REPORTE_TICKET_USUARIO[tipo_usuario?:string, usuario_cis?:List<string>, " + FILTROS + "] "
                        + "(tipo_usuario: ASIGNADO, por defecto, o SOLICITANTE)")
                .ejecuta(controlador::listarPorUsuario);
        registrador.comando("LIST_REPORTE_TICKET_CATEGORIA")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_REPORTE_TICKET_CATEGORIA[categoria_ids?:List<int>, " + FILTROS + "]")
                .ejecuta(controlador::listarPorCategoria);
        registrador.comando("LIST_REPORTE_TICKET_PRIORIDAD")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_REPORTE_TICKET_PRIORIDAD[prioridad_codigos?:List<string>, " + FILTROS + "]")
                .ejecuta(controlador::listarPorPrioridad);
        registrador.comando("VIEW_REPORTE_BOT")
                .roles(RolSistema.DIRECTOR)
                .uso("VIEW_REPORTE_BOT[desde?:fecha, hasta?:fecha]")
                .ejecuta(controlador::verBot);
        registrador.comando("LIST_REPORTE_CIERRE")
                .roles(RolSistema.DIRECTOR)
                .uso("LIST_REPORTE_CIERRE[tipo_cierre?:string, tecnico_ci?:string, " + FILTROS
                        + ", pagina?:int, limite?:int] (tipo_cierre: CORRECTO o MANUAL)")
                .ejecuta(controlador::listarCierres);
    }
}
