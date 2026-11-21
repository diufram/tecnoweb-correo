package com.tecnoweb.correo.modules.rol;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import java.util.ArrayList;
import java.util.List;

public class RolServicio {
    private static final String[] ENCABEZADO = {"Id", "Rol"};

    private final RolRepositorio repositorio;

    public RolServicio() {
        this(new RolRepositorio());
    }

    public RolServicio(RolRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(0);
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        repositorio.listar().forEach(rol -> filas.add(new String[] {String.valueOf(rol.getId()), rol.getNombre()}));
        return new RespuestaDTO("Roles", filas.toArray(new String[0][]), null);
    }
}
