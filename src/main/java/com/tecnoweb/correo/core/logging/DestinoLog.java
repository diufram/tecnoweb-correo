package com.tecnoweb.correo.core.logging;

public interface DestinoLog {
    void escribir(NivelLog nivel, String origen, String mensaje, Throwable causa);
}
