package com.tecnoweb.correo.core.email;

import java.util.function.Consumer;

public interface LectorDeCorreo {
    void leerPendientes(Consumer<CorreoRecibido> alRecibir);

    int contarPendientes();
}
