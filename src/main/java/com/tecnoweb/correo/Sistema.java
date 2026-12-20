package com.tecnoweb.correo;

import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.ConfiguracionBd;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.ManejadorErrorBd;
import com.tecnoweb.correo.core.database.MigracionesDeEsquema;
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
import com.tecnoweb.correo.modules.interaccion.BotDeSoporte;
import com.tecnoweb.correo.modules.interaccion.ConocimientoFaq;
import com.tecnoweb.correo.modules.interaccion.InteraccionComandos;
import com.tecnoweb.correo.modules.interaccion.InteraccionControlador;
import com.tecnoweb.correo.modules.interaccion.InteraccionServicio;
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
        InteraccionServicio interacciones) {
    public static Sistema construir(Function<String, String> entorno, Logger logger) {
        ConfiguracionBd configuracionBd = ConfiguracionBd.desde(entorno);
        ConexionBd conexion = new ConexionBd(configuracionBd);
        Db.iniciar(conexion);

        AsistenteLlm asistente = new ClienteGroq(ConfiguracionGroq.desde(entorno), logger.paraOrigen("GROQ"));

        RegistradorDeComandos registrador = new RegistradorDeComandos();
        UsuarioServicio usuarioServicio = new UsuarioServicio();
        registrador.registrar(new UsuarioComandos(new UsuarioControlador(usuarioServicio)));
        BotDeSoporte bot = new BotDeSoporte(asistente, new ConocimientoFaq(), logger.paraOrigen("BOT"));
        InteraccionServicio interacciones = new InteraccionServicio(bot);
        registrador.registrar(new InteraccionComandos(new InteraccionControlador(interacciones)));

        ManejadorDeErrores manejadorDeErrores = new ManejadorDeErrores(List.of(
                new ManejadorErrorBd(),
                new ManejadorErrorAplicacion(),
                new ManejadorErrorInesperado()), logger.paraOrigen("ERRORES"));

        ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador);
        ProveedorDeCorreo correo = proveedoresDeCorreo().crearElConfigurado(entorno, logger);
        ColaDeReintentos colaDeReintentos = new ColaDeReintentos(correo.enviador(), logger.paraOrigen("CORREO"));
        ProcesadorDeCorreo procesadorDeCorreo = new ProcesadorDeCorreo(procesador, manejadorDeErrores,
                new PlantillaHtml(), correo, colaDeReintentos, logger.paraOrigen("CORREO"));
        ServicioDeCorreo servicioDeCorreo = new ServicioDeCorreo(correo, procesadorDeCorreo,
                logger.paraOrigen("CORREO"));

        return new Sistema(new MigracionesDeEsquema(configuracionBd), conexion, procesador, manejadorDeErrores,
                correo, servicioDeCorreo, asistente, colaDeReintentos, interacciones);
    }

    public static ProveedoresDeCorreo proveedoresDeCorreo() {
        return new ProveedoresDeCorreo(Map.of(
                "propio", ProveedorPropio::new,
                "gmail", ProveedorGmail::new));
    }
}
