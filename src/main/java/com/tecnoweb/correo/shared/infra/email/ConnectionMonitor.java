package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.net.Socket;

public class ConnectionMonitor implements Runnable {

    @Override
    public void run() {
        checkPop3Connection();
        checkSmtpConnection();
    }

    private void checkPop3Connection() {
        try (Socket socket = new Socket("mail.tecnoweb.org.bo", 110)) {
            AppLogger.success("MONITOR", "POP3 accesible");
        } catch (Exception e) {
            AppLogger.warning("MONITOR", "POP3 no accesible - " + e.getMessage());
        }
    }

    private void checkSmtpConnection() {
        try (Socket socket = new Socket("mail.tecnoweb.org.bo", 25)) {
            AppLogger.success("MONITOR", "SMTP accesible");
        } catch (Exception e) {
            AppLogger.warning("MONITOR", "SMTP no accesible - " + e.getMessage());
        }
    }
}
