package com.tecnoweb.correo;

import com.tecnoweb.correo.core.adjuntos.AlmacenDeAdjuntos;
import com.tecnoweb.correo.core.adjuntos.ConfiguracionAdjuntos;
import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.ConfiguracionBd;
import com.tecnoweb.correo.core.database.ConfiguracionSshBd;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.ManejadorErrorBd;
import com.tecnoweb.correo.core.database.MigracionesDeEsquema;
import com.tecnoweb.correo.core.database.TunelSshBd;
import com.tecnoweb.correo.core.email.ColaDeReintentos;
import com.tecnoweb.correo.core.email.ProcesadorDeCorreo;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.email.ProveedoresDeCorreo;
import com.tecnoweb.correo.core.email.ServicioDeCorreo;
import com.tecnoweb.correo.core.email.gmail.ProveedorGmail;
import com.tecnoweb.correo.core.email.propio.ProveedorPropio;
import com.tecnoweb.correo.core.errores.ManejadorDeErrores;
import com.tecnoweb.correo.core.errores.ManejadorErrorAplicacion;
import com.tecnoweb.correo.core.errores.ManejadorErrorInesperado;
import com.tecnoweb.correo.core.llm.AsistenteLlm;
import com.tecnoweb.correo.core.llm.ClienteGroq;
import com.tecnoweb.correo.core.llm.ConfiguracionGroq;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.modules.asignacion.AsignacionComandos;
import com.tecnoweb.correo.modules.asignacion.AsignacionControlador;
import com.tecnoweb.correo.modules.asignacion.AsignacionServicio;
import com.tecnoweb.correo.modules.auditoria.AuditoriaComandos;
import com.tecnoweb.correo.modules.auditoria.AuditoriaControlador;
import com.tecnoweb.correo.modules.auditoria.AuditoriaServicio;
import com.tecnoweb.correo.modules.bandeja.BandejaComandos;
import com.tecnoweb.correo.modules.bandeja.BandejaControlador;
import com.tecnoweb.correo.modules.bandeja.BandejaServicio;
import com.tecnoweb.correo.modules.categoria.CategoriaComandos;
import com.tecnoweb.correo.modules.categoria.CategoriaControlador;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.metricas.MetricasComandos;
import com.tecnoweb.correo.modules.metricas.MetricasControlador;
import com.tecnoweb.correo.modules.metricas.MetricasServicio;
import com.tecnoweb.correo.modules.faq.FaqComandos;
import com.tecnoweb.correo.modules.faq.FaqControlador;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.interaccion.BotDeSoporte;
import com.tecnoweb.correo.modules.interaccion.ConocimientoFaq;
import com.tecnoweb.correo.modules.interaccion.InteraccionComandos;
import com.tecnoweb.correo.modules.interaccion.InteraccionControlador;
import com.tecnoweb.correo.modules.interaccion.InteraccionServicio;
import com.tecnoweb.correo.modules.notificacion.NotificacionComandos;
import com.tecnoweb.correo.modules.notificacion.NotificacionControlador;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.prioridad.PrioridadComandos;
import com.tecnoweb.correo.modules.prioridad.PrioridadControlador;
import com.tecnoweb.correo.modules.prioridad.PrioridadServicio;
import com.tecnoweb.correo.modules.reporte.ReporteComandos;
import com.tecnoweb.correo.modules.reporte.ReporteControlador;
import com.tecnoweb.correo.modules.reporte.ReporteServicio;
import com.tecnoweb.correo.modules.ticket.TicketComandos;
import com.tecnoweb.correo.modules.ticket.TicketControlador;
import com.tecnoweb.correo.modules.ticket.RespuestasDeTicketPorCorreo;
import com.tecnoweb.correo.modules.ticket.TicketServicio;
import com.tecnoweb.correo.modules.usuario.UsuarioComandos;
import com.tecnoweb.correo.modules.usuario.UsuarioControlador;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import com.tecnoweb.correo.utils.PlantillaHtml;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public record Sistema(
        MigracionesDeEsquema migraciones,
        ConexionBd conexion,
        ProcesadorDeComandos procesador,
        ManejadorDeErrores manejadorDeErrores,
        ProveedorDeCorreo correo,
        ServicioDeCorreo servicioDeCorreo,
        AsistenteLlm asistente,
        ColaDeReintentos colaDeReintentos,
        InteraccionServicio interacciones,
        TicketServicio tickets) {
    public static Sistema construir(Function<String, String> entorno, Logger logger) {
        TunelSshBd tunelSsh = TunelSshBd.abrir(ConfiguracionBd.desde(entorno), ConfiguracionSshBd.desde(entorno),
                logger.paraOrigen("DATABASE"));
        ConfiguracionBd configuracionBd = tunelSsh.configuracionEfectiva();
        ConexionBd conexion = new ConexionBd(configuracionBd, tunelSsh);
        try {
            Db.iniciar(conexion);

            AsistenteLlm asistente = new ClienteGroq(ConfiguracionGroq.desde(entorno), logger.paraOrigen("GROQ"));
            ProveedorDeCorreo correo = proveedoresDeCorreo().crearElConfigurado(entorno, logger);
            AlmacenDeAdjuntos adjuntos = new AlmacenDeAdjuntos(ConfiguracionAdjuntos.desde(entorno));
            ColaDeReintentos colaDeReintentos = new ColaDeReintentos(correo.enviador(), logger.paraOrigen("CORREO"));

            RegistradorDeComandos registrador = new RegistradorDeComandos();
            UsuarioServicio usuarioServicio = new UsuarioServicio();
            registrador.registrar(new UsuarioComandos(new UsuarioControlador(usuarioServicio)));
            registrador.registrar(new CategoriaComandos(new CategoriaControlador(new CategoriaServicio())));
            registrador.registrar(new PrioridadComandos(new PrioridadControlador(new PrioridadServicio())));
            registrador.registrar(new FaqComandos(new FaqControlador(new FaqServicio())));
            BotDeSoporte bot = new BotDeSoporte(asistente, new ConocimientoFaq(), logger.paraOrigen("BOT"));
            InteraccionServicio interacciones = new InteraccionServicio(bot);
            registrador.registrar(new InteraccionComandos(new InteraccionControlador(interacciones)));
            TicketServicio ticketServicio = new TicketServicio(adjuntos, dominioDe(correo.correoDelSistema()),
                    colaDeReintentos, new PlantillaHtml());
            registrador.registrar(new TicketComandos(new TicketControlador(ticketServicio)));
            registrador.registrar(new NotificacionComandos(new NotificacionControlador(new NotificacionServicio())));
            registrador.registrar(new AsignacionComandos(new AsignacionControlador(new AsignacionServicio())));
            registrador.registrar(new BandejaComandos(new BandejaControlador(new BandejaServicio())));
            registrador.registrar(new AuditoriaComandos(new AuditoriaControlador(new AuditoriaServicio())));
            registrador.registrar(new MetricasComandos(new MetricasControlador(new MetricasServicio())));
            registrador.registrar(new ReporteComandos(new ReporteControlador(new ReporteServicio())));

            ManejadorDeErrores manejadorDeErrores = new ManejadorDeErrores(List.of(
                    new ManejadorErrorBd(),
                    new ManejadorErrorAplicacion(),
                    new ManejadorErrorInesperado()), logger.paraOrigen("ERRORES"));

            ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador);
            ProcesadorDeCorreo procesadorDeCorreo = new ProcesadorDeCorreo(procesador, manejadorDeErrores,
                    new PlantillaHtml(), correo, colaDeReintentos,
                    List.of(new RespuestasDeTicketPorCorreo(ticketServicio)), logger.paraOrigen("CORREO"));
            ServicioDeCorreo servicioDeCorreo = new ServicioDeCorreo(correo, procesadorDeCorreo,
                    logger.paraOrigen("CORREO"));

            return new Sistema(new MigracionesDeEsquema(configuracionBd), conexion, procesador, manejadorDeErrores,
                    correo, servicioDeCorreo, asistente, colaDeReintentos, interacciones,
                    ticketServicio);
        } catch (RuntimeException ex) {
            conexion.close();
            throw ex;
        }
    }

    /** El dominio del correo del sistema, que usan los Message-ID propios (por ejemplo, el hilo de un ticket). */
    private static String dominioDe(String correoDelSistema) {
        int arroba = correoDelSistema == null ? -1 : correoDelSistema.lastIndexOf('@');
        return arroba < 0 || arroba == correoDelSistema.length() - 1 ? "mesa-de-ayuda.local"
                : correoDelSistema.substring(arroba + 1).trim();
    }

    public static ProveedoresDeCorreo proveedoresDeCorreo() {
        return new ProveedoresDeCorreo(Map.of(
                "propio", ProveedorPropio::new,
                "gmail", ProveedorGmail::new));
    }
}
