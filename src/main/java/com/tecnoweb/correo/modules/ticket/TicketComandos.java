package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.comandos.ModuloDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class TicketComandos implements ModuloDeComandos {
    private final TicketControlador controlador;

    public TicketComandos(TicketControlador controlador) {
        this.controlador = controlador;
    }

    @Override
    public void declarar(RegistradorDeComandos registrador) {
        registrador.comando("LIST_TICKET")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("LIST_TICKET[estado?:string, prioridad_codigo?:string, categoria_id?:int, tecnico_ci?:string, "
                        + "solicitante_ci?:string, desde?:fecha, hasta?:fecha, pagina?:int, limite?:int]")
                .ejecuta(controlador::listar);
        registrador.comando("VIEW_TICKET")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_TICKET[codigo:string]")
                .ejecuta(controlador::ver);
        registrador.comando("VIEW_ADJUNTO")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("VIEW_ADJUNTO[id:int]")
                .ejecuta(controlador::verAdjunto);
        registrador.comando("INSERT_TICKET")
                .roles(RolSistema.DOCENTE, RolSistema.ESTUDIANTE, RolSistema.VISITANTE)
                .uso("INSERT_TICKET[asunto:string, prioridad_codigo:string, categoria_ids:List<int>] "
                        + "(la descripción es el cuerpo del correo; los adjuntos son los del correo)")
                .ejecuta(controlador::insertar);
        registrador.comando("INSERT_TICKET_MENSAJE")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("INSERT_TICKET_MENSAJE[ticket_codigo:string] (el mensaje es el cuerpo del correo; "
                        + "los archivos adjuntos del correo viajan al solicitante)")
                .ejecuta(controlador::insertarMensaje);
        registrador.comando("UPDATE_TICKET")
                .roles(RolSistema.DIRECTOR, RolSistema.TECNICO)
                .uso("UPDATE_TICKET[codigo:string, descripcion?:string, estado?:string] (estado: RESUELTO o CERRADO)")
                .ejecuta(controlador::actualizar);
        registrador.comando("DELETE_TICKET")
                .roles(RolSistema.DIRECTOR)
                .uso("DELETE_TICKET[codigo:string, motivo:string]")
                .ejecuta(controlador::cerrar);
    }
}
