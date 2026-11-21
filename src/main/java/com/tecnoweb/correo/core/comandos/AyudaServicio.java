package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.dto.RespuestaDTO;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Comando global {@code AYUDA}: lista los comandos que el remitente puede ejecutar, tomados de los servicios. */
public class AyudaServicio extends ServicioComandos {

    private static final String[] ENCABEZADO = {"Comando", "Acceso", "Uso"};

    private final Supplier<Collection<ServicioComandos>> servicios;
    private final ProveedorRoles proveedorRoles;

    public AyudaServicio(Supplier<Collection<ServicioComandos>> servicios, ProveedorRoles proveedorRoles) {
        this.servicios = servicios;
        this.proveedorRoles = proveedorRoles;
    }

    @Override
    public List<Comando> comandos() {
        return List.of(Comando.de("AYUDA").acceso(Acceso.PUBLICO).ejecuta(this::listar));
    }

    @Override
    protected Optional<String> rolActivoDe(String correo) {
        return proveedorRoles.rolActivoDe(correo);
    }

    private RespuestaDTO listar(Solicitud solicitud) {
        Optional<String> rol = rolActivoDe(solicitud.remitente());
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        servicios.get().stream()
                .flatMap(servicio -> servicio.comandos().stream())
                .filter(comando -> comando.acceso().permite(rol))
                .forEach(comando -> filas.add(new String[] {
                    comando.nombre(), comando.acceso().descripcion(), comando.uso()
                }));
        return new RespuestaDTO("Ayuda de Comandos", filas.toArray(new String[0][]), null);
    }
}
