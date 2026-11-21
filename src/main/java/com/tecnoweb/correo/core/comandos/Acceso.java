package com.tecnoweb.correo.core.comandos;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/** Quién puede ejecutar un comando: cualquier remitente (público) o usuarios activos con ciertos roles. */
public final class Acceso {

    public static final Acceso PUBLICO = new Acceso(Set.of());

    private final Set<String> roles;

    private Acceso(Set<String> roles) {
        this.roles = roles;
    }

    public static Acceso roles(String... roles) {
        return new Acceso(new TreeSet<>(Arrays.asList(roles)));
    }

    public boolean esPublico() {
        return roles.isEmpty();
    }

    /** @param rolActivo rol del remitente si es un usuario activo; vacío si no está registrado */
    public boolean permite(Optional<String> rolActivo) {
        return esPublico() || rolActivo.filter(roles::contains).isPresent();
    }

    public String descripcion() {
        return esPublico() ? "Público" : String.join(", ", roles);
    }
}
