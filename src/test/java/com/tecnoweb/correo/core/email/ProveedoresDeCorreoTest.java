package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.email.gmail.ProveedorGmail;
import com.tecnoweb.correo.core.email.propio.ProveedorPropio;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProveedoresDeCorreoTest {
    private static final Map<String, String> ENTORNO = Map.of(
            "MAIL_HOST", "localhost",
            "MAIL_EMAIL", "mesa@tecnoweb.org.bo",
            "MAIL_USER", "usuario",
            "MAIL_PASS", "clave",
            "MAIL_PORT_POP3", "110",
            "MAIL_PORT_SMTP", "25",
            "GMAIL_ADDRESS", "mesa@gmail.com",
            "GMAIL_CLIENT_ID", "id",
            "GMAIL_CLIENT_SECRET", "secreto",
            "GMAIL_REFRESH_TOKEN", "refresco");

    private final Logger logger = new Logger("CORREO", List.of());
    private final ProveedoresDeCorreo proveedores = new ProveedoresDeCorreo(Map.of(
            "propio", ProveedorPropio::new,
            "gmail", ProveedorGmail::new));

    @Test
    void creaCadaProveedorRegistradoSinImportarMayusculasNiEspacios() {
        assertInstanceOf(ProveedorPropio.class, proveedores.crear("  Propio ", ENTORNO::get, logger));
        assertInstanceOf(ProveedorGmail.class, proveedores.crear("GMAIL", ENTORNO::get, logger));
    }

    @Test
    void elProveedorConfiguradoSeEligeConMailProvider() {
        Map<String, String> entorno = new java.util.HashMap<>(ENTORNO);
        entorno.put("MAIL_PROVIDER", "gmail");

        ProveedorDeCorreo proveedor = proveedores.crearElConfigurado(entorno::get, logger);

        assertInstanceOf(ProveedorGmail.class, proveedor);
        assertNotNull(proveedor.lector());
        assertNotNull(proveedor.enviador());
    }

    @Test
    void unProveedorNuevoSeAgregaSinTocarElSelector() {
        ProveedorDeCorreo falso = new ProveedorDeCorreo() {
            @Override
            public LectorDeCorreo lector() {
                return alRecibir -> { };
            }

            @Override
            public EnviadorDeCorreo enviador() {
                return (destinatario, asunto, cuerpo) -> ResultadoEnvio.exito();
            }
        };
        ProveedoresDeCorreo conFalso = new ProveedoresDeCorreo(Map.of("falso", (entorno, log) -> falso));

        assertSame(falso, conFalso.crear("falso", ENTORNO::get, logger));
    }

    @Test
    void rechazaUnProveedorDesconocidoNombrandoloEnElMensaje() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> proveedores.crear("yahoo", ENTORNO::get, logger));

        assertTrue(error.getMessage().contains("yahoo"));
    }

    @Test
    void exigeDefinirMailProviderCuandoSeUsaElConfigurado() {
        assertThrows(IllegalArgumentException.class, () -> proveedores.crearElConfigurado(ENTORNO::get, logger));
    }
}
