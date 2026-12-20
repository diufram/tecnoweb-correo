package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.errores.ManejadorDeErrores;
import com.tecnoweb.correo.core.errores.ManejadorErrorInesperado;
import com.tecnoweb.correo.core.errores.ResultadoManejo;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.utils.PlantillaHtml;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Qué se hace con cada correo recibido, igual para todos los proveedores: descartar los automáticos, ejecutar el
 * comando del asunto y responder con el resultado o con el error.
 */
public class ProcesadorDeCorreo {
    static final int MAXIMO_IDS_RECORDADOS = 1000;

    private final ProcesadorDeComandos comandos;
    private final ManejadorDeErrores manejadorDeErrores;
    private final PlantillaHtml plantilla;
    private final EnviadorDeCorreo enviador;
    private final FiltroDeAutomaticos filtro;
    private final Logger logger;
    private final Set<String> idsProcesados = new LinkedHashSet<>();

    public ProcesadorDeCorreo(ProcesadorDeComandos comandos, ManejadorDeErrores manejadorDeErrores,
            PlantillaHtml plantilla, ProveedorDeCorreo proveedor, Logger logger) {
        this(comandos, manejadorDeErrores, plantilla, proveedor, proveedor.enviador(), logger);
    }

    /** Igual que el anterior, pero con otro enviador (por ejemplo, uno con cola de reintentos). */
    public ProcesadorDeCorreo(ProcesadorDeComandos comandos, ManejadorDeErrores manejadorDeErrores,
            PlantillaHtml plantilla, ProveedorDeCorreo proveedor, EnviadorDeCorreo enviador, Logger logger) {
        this(comandos, manejadorDeErrores, plantilla, enviador,
                new FiltroDeAutomaticos(proveedor.correoDelSistema()), logger);
    }

    ProcesadorDeCorreo(ProcesadorDeComandos comandos, ManejadorDeErrores manejadorDeErrores, PlantillaHtml plantilla,
            EnviadorDeCorreo enviador, FiltroDeAutomaticos filtro, Logger logger) {
        this.comandos = comandos;
        this.manejadorDeErrores = manejadorDeErrores;
        this.plantilla = plantilla;
        this.enviador = enviador;
        this.filtro = filtro;
        this.logger = logger;
    }

    /**
     * Procesa un correo. Si termina sin lanzar, el lector lo da por procesado (lo marca leído o lo borra).
     * Lanza solo cuando el error pide reintentar (por ejemplo, la base de datos no responde): así el correo
     * se conserva en el buzón y se vuelve a intentar en la siguiente revisión.
     */
    public synchronized void procesar(CorreoRecibido correo) {
        if (idsProcesados.contains(correo.idMensaje())) {
            logger.advertir("el correo " + correo.idMensaje() + " ya se procesó en esta ejecución, se ignora");
            return;
        }
        Optional<String> motivo = filtro.motivoParaDescartar(correo);
        if (motivo.isPresent()) {
            logger.informar("se descarta el correo de " + correo.remitente() + " sin responder: " + motivo.get());
            recordar(correo.idMensaje());
            return;
        }

        String asunto;
        String html;
        try {
            Respuesta respuesta = comandos.procesar(correo.asunto(), correo.cuerpo(), correo.remitente());
            asunto = plantilla.asuntoDe(respuesta);
            html = plantilla.renderizar(respuesta);
            logger.informar("comando ejecutado para " + correo.remitente() + ": " + respuesta.titulo());
        } catch (RuntimeException ex) {
            ResultadoManejo manejo = manejadorDeErrores.manejar(ex);
            if (manejo.reintentar()) {
                throw ex;
            }
            asunto = plantilla.asuntoDeError(manejo.codigo().orElse(null));
            html = plantilla.renderizarError(
                    manejo.mensajeParaUsuario().orElse(ManejadorErrorInesperado.MENSAJE_PARA_USUARIO),
                    manejo.codigo().orElse(null));
        }

        recordar(correo.idMensaje());
        ResultadoEnvio envio = enviador.enviar(correo.remitente(), asunto, html, correo.idMensaje());
        if (!envio.esExitoso()) {
            logger.error("no se pudo responder a " + correo.remitente() + " (" + envio.estado() + "): "
                    + envio.mensajeError() + ". El correo se da por procesado para no repetir el comando.");
        }
    }

    private void recordar(String idMensaje) {
        idsProcesados.add(idMensaje);
        if (idsProcesados.size() > MAXIMO_IDS_RECORDADOS) {
            Iterator<String> masAntiguo = idsProcesados.iterator();
            masAntiguo.next();
            masAntiguo.remove();
        }
    }
}
