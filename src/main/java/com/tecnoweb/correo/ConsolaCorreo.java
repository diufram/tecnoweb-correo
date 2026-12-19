package com.tecnoweb.correo;

import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.email.ProveedorDeCorreo;
import com.tecnoweb.correo.core.email.ResultadoEnvio;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.utils.PlantillaHtml;
import io.github.cdimascio.dotenv.Dotenv;

public class ConsolaCorreo {
    private static final String COMANDO_BASE =
            "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.ConsolaCorreo\" -Dexec.args=\"";

    public static void main(String[] args) {
        Logger logger = ConfiguradorLogs.crearLogger("CORREO");
        if (args.length != 2 || !"probar".equals(args[0])) {
            logger.informar("Probar: " + COMANDO_BASE + "probar destinatario@correo.com\"");
            return;
        }
        probar(args[1], logger);
    }

    private static void probar(String destinatario, Logger logger) {
        ProveedorDeCorreo correo = Sistema.proveedoresDeCorreo()
                .crearElConfigurado(Dotenv.configure().ignoreIfMissing().load()::get, logger);
        logger.informar("Correos pendientes en el buzón: " + correo.lector().contarPendientes());
        Respuesta prueba = new Respuesta.Mensaje("Prueba de conexión", "Si lees este correo, el envío funciona.");
        ResultadoEnvio resultado = correo.enviador()
                .enviar(destinatario, "Prueba de la mesa de ayuda", new PlantillaHtml().renderizar(prueba));
        if (resultado.esExitoso()) {
            logger.exito("Correo de prueba enviado a " + destinatario);
        } else {
            logger.error("No se pudo enviar el correo de prueba: " + resultado.mensajeError());
        }
    }
}
