package com.tecnoweb.correo.modules.rol;

import com.tecnoweb.correo.core.comandos.Solicitud;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.database.models.Rol;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RolServicio {

    private static final String[] ENCABEZADO = {"Id", "Rol"};

    private final RolRepositorio repositorio;

    public RolServicio() {
        this(new RolRepositorio());
    }

    public RolServicio(RolRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    /** {@code LISTAR_ROL[*]} */
    public RespuestaDTO listar(Solicitud solicitud) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        repositorio.listar().forEach(rol -> filas.add(new String[] {String.valueOf(rol.getId()), rol.getNombre()}));
        return new RespuestaDTO("Roles", filas.toArray(new String[0][]), null);
    }

    public Optional<Rol> buscarPorNombre(String nombre) {
        return repositorio.buscarPorNombre(nombre);
    }

    public List<String> nombres() {
        return repositorio.listar().stream().map(Rol::getNombre).toList();
    }
}
