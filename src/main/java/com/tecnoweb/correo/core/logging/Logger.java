package com.tecnoweb.correo.core.logging;

import java.util.List;

public class Logger {
    private final String origen;
    private final List<DestinoLog> destinos;

    public Logger(String origen, List<DestinoLog> destinos) {
        this.origen = origen;
        this.destinos = List.copyOf(destinos);
    }

    public Logger paraOrigen(String nuevoOrigen) {
        return new Logger(nuevoOrigen, destinos);
    }

    public void informar(String mensaje) {
        registrar(NivelLog.INFO, mensaje, null);
    }

    public void exito(String mensaje) {
        registrar(NivelLog.EXITO, mensaje, null);
    }

    public void advertir(String mensaje) {
        registrar(NivelLog.ADVERTENCIA, mensaje, null);
    }

    public void error(String mensaje) {
        registrar(NivelLog.ERROR, mensaje, null);
    }

    public void error(String mensaje, Throwable causa) {
        registrar(NivelLog.ERROR, mensaje, causa);
    }

    private void registrar(NivelLog nivel, String mensaje, Throwable causa) {
        destinos.forEach(destino -> destino.escribir(nivel, origen, mensaje, causa));
    }
}
