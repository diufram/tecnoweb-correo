package com.tecnoweb.correo.core.database;

import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.UIKeyboardInteractive;
import com.jcraft.jsch.UserInfo;
import com.tecnoweb.correo.core.logging.Logger;

/**
 * Abre un túnel SSH local (port forwarding) hacia el servidor PostgreSQL remoto cuando {@code DB_SSH_ENABLED=true},
 * replicando el comportamiento de la pestaña SSH de DBeaver.
 */
public final class TunelSshBd implements AutoCloseable {
    private static final String LOOPBACK_LOCAL = "127.0.0.1";
    private static final int KEEP_ALIVE_MS = 30_000;
    private static final int KEEP_ALIVE_INTENTOS = 3;

    private final ConfiguracionBd configuracionEfectiva;
    private final Session sesion;
    private final Logger logger;

    private TunelSshBd(ConfiguracionBd configuracionEfectiva, Session sesion, Logger logger) {
        this.configuracionEfectiva = configuracionEfectiva;
        this.sesion = sesion;
        this.logger = logger;
    }

    public static TunelSshBd abrir(ConfiguracionBd bd, ConfiguracionSshBd ssh, Logger logger) {
        if (!ssh.habilitado()) {
            return new TunelSshBd(bd, null, logger);
        }

        int puertoRemoto = parsearPuertoBd(bd.puerto());
        // Si DB_HOST coincide con DB_SSH_HOST, dentro del VPS PostgreSQL escucha en 127.0.0.1
        String hostRemoto = bd.host().trim().equalsIgnoreCase(ssh.host()) ? LOOPBACK_LOCAL : bd.host().trim();

        Session sesion = null;
        try {
            JSch jsch = new JSch();
            sesion = jsch.getSession(ssh.usuario(), ssh.host(), ssh.puerto());
            sesion.setPassword(ssh.contrasenia());
            sesion.setUserInfo(new CredencialesInteractivasSsh(ssh.contrasenia()));
            sesion.setConfig("StrictHostKeyChecking", "no");
            sesion.setConfig("PreferredAuthentications", "password,keyboard-interactive");
            sesion.setServerAliveInterval(KEEP_ALIVE_MS);
            sesion.setServerAliveCountMax(KEEP_ALIVE_INTENTOS);

            logger.informar("Conectando túnel SSH hacia " + ssh.usuario() + "@" + ssh.host() + ":" + ssh.puerto() + "...");
            sesion.connect(ssh.timeoutMilisegundos());

            int puertoLocal = sesion.setPortForwardingL(LOOPBACK_LOCAL, 0, hostRemoto, puertoRemoto);
            logger.exito("Túnel SSH establecido: " + LOOPBACK_LOCAL + ":" + puertoLocal + " -> "
                    + ssh.usuario() + "@" + ssh.host() + ":" + ssh.puerto() + " -> " + hostRemoto + ":" + puertoRemoto);

            ConfiguracionBd reenviada = new ConfiguracionBd(
                    LOOPBACK_LOCAL,
                    String.valueOf(puertoLocal),
                    bd.baseDatos(),
                    bd.usuario(),
                    bd.contrasenia());
            return new TunelSshBd(reenviada, sesion, logger);
        } catch (JSchException ex) {
            if (sesion != null && sesion.isConnected()) {
                sesion.disconnect();
            }
            throw new IllegalStateException("No se pudo abrir el túnel SSH hacia " + ssh.usuario() + "@"
                    + ssh.host() + ":" + ssh.puerto() + " (" + ex.getMessage()
                    + "). Revisa DB_SSH_HOST, DB_SSH_PORT, DB_SSH_USER y DB_SSH_PASS en .env.", ex);
        }
    }

    public ConfiguracionBd configuracionEfectiva() {
        return configuracionEfectiva;
    }

    @Override
    public void close() {
        if (sesion != null && sesion.isConnected()) {
            sesion.disconnect();
            if (logger != null) {
                logger.informar("Túnel SSH cerrado");
            }
        }
    }

    private static int parsearPuertoBd(String puerto) {
        try {
            int numero = Integer.parseInt(puerto.trim());
            if (numero < 1 || numero > 65535) {
                throw new NumberFormatException();
            }
            return numero;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("DB_PORT no es un puerto válido: '" + puerto + "'");
        }
    }

    /** Soporta tanto autenticación SSH 'password' directa como PAM 'keyboard-interactive' en servidores Linux. */
    private static final class CredencialesInteractivasSsh implements UserInfo, UIKeyboardInteractive {
        private final String contrasenia;

        private CredencialesInteractivasSsh(String contrasenia) {
            this.contrasenia = contrasenia;
        }

        @Override
        public String getPassword() {
            return contrasenia;
        }

        @Override
        public boolean promptPassword(String message) {
            return true;
        }

        @Override
        public String getPassphrase() {
            return null;
        }

        @Override
        public boolean promptPassphrase(String message) {
            return false;
        }

        @Override
        public boolean promptYesNo(String message) {
            return true;
        }

        @Override
        public void showMessage(String message) {
        }

        @Override
        public String[] promptKeyboardInteractive(String destination, String name, String instruction, String[] prompt,
                boolean[] echo) {
            if (prompt == null || prompt.length == 0) {
                return new String[0];
            }
            String[] respuestas = new String[prompt.length];
            for (int i = 0; i < prompt.length; i++) {
                respuestas[i] = contrasenia;
            }
            return respuestas;
        }
    }
}
