package com.tecnoweb.correo.modules.bandeja;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class BandejaComandos implements ModuloDeComandos {
    private final BandejaControlador controlador;

    public BandejaComandos(BandejaControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_BANDEJA")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_BANDEJA[tipo:string, pagina?:int, limite?:int] (tipo: MIS_TICKETS, POR_RESPONDER, "
                        + "ESPERANDO_CLIENTE, SLA_EN_RIESGO, RESUELTOS; solo el director: SIN_ASIGNAR, SOLICITUDES)")
                .ejecuta(controlador::listar);
        registrador.comando("LIST_TICKET_HISTORIAL")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_TICKET_HISTORIAL[ticket_codigo:string, tipo_evento?:string]")
                .ejecuta(controlador::historial);
    }
}
