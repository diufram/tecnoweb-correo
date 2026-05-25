package com.tecnoweb.correo.modules.propietario;

import com.tecnoweb.correo.shared.infra.db.models.Propietario;

public class PropietarioService {

    private final PropietarioRepository repository = new PropietarioRepository();

    public Propietario findById(Long id) {
        return repository.getAsPropietario(id);
    }

}
