package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Bitacora;
import java.net.Socket;

public class MonitorConexion implements Runnable {

    @Override
    public void run() {
        verificarConexionPop3();
        verificarConexionSmtp();
    }

    private void verificarConexionPop3() {
        try (Socket socket = new Socket("mail.tecnoweb.org.bo", 110)) {
            Bitacora.exito("MONITOR", "POP3 accesible");
        } catch (Exception e) {
            Bitacora.advertir("MONITOR", "POP3 no accesible - " + e.getMessage());
        }
    }

    private void verificarConexionSmtp() {
        try (Socket socket = new Socket("mail.tecnoweb.org.bo", 25)) {
            Bitacora.exito("MONITOR", "SMTP accesible");
        } catch (Exception e) {
            Bitacora.advertir("MONITOR", "SMTP no accesible - " + e.getMessage());
        }
    }
}
