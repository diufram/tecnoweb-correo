package com.tecnoweb.correo.shared.infra.email;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Component
public class MailScheduler {

    private final HiloPOPServer hiloPOPServer;

    public MailScheduler() {
        this.hiloPOPServer = new HiloPOPServer();
    }

    // Se ejecuta cada 30 segundos (equivalente al scheduler previo)
    @Scheduled(fixedRate = 30, timeUnit = TimeUnit.SECONDS)
    public void runPopServer() {
        hiloPOPServer.run();
    }
}
