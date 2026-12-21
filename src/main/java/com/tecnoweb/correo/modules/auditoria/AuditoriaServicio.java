package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.InteraccionBot;
import com.tecnoweb.correo.core.models.InteraccionMensaje;
import java.util.List;

/** Solo consulta: la auditoría sirve para revisar las conversaciones, no para cambiarlas. */
public class AuditoriaServicio {
    public record VistaDeConversacion(InteraccionBot conversacion, List<InteraccionMensaje> mensajes) {
    }

    public Pagina<InteraccionBot.Resumen> listar(InteraccionBot.FiltroAuditoria filtro, Paginacion paginacion) {
        return new Pagina<>(InteraccionBot.listarAuditoria(filtro, paginacion.limite(), paginacion.desplazamiento()),
                InteraccionBot.contarAuditoria(filtro), paginacion.pagina(), paginacion.limite());
    }

    public VistaDeConversacion ver(Long id) {
        InteraccionBot conversacion = InteraccionBot.buscarPorId(id)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe la conversación " + id + "."));
        return new VistaDeConversacion(conversacion, InteraccionMensaje.listarPorInteraccion(id));
    }
}
