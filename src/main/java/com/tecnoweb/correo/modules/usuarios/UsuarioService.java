package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.infra.db.models.User;
import java.util.List;

public class UsuarioService {

    private final UsuarioRepository repository;

    public UsuarioService() {
        this.repository = new UsuarioRepository();
    }

    public List<User> findAll() {
        return repository.findAll();
    }

    public User findById(Long id) {
        return repository.findById(id);
    }

    public User create(User usuario) {
        return repository.save(usuario);
    }

    public User update(Long id, User usuario) {
        usuario.setId(id);
        return repository.save(usuario);
    }

    public void delete(Long id) {
        repository.delete(id);
    }
}
