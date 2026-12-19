package com.tecnoweb.correo.core.seguridad;

import at.favre.lib.crypto.bcrypt.BCrypt;

public class HashContrasenia {
    private static final int COSTO = 12;

    public String hashear(String contrasenia) {
        return BCrypt.withDefaults().hashToString(COSTO, contrasenia.toCharArray());
    }

    public boolean coincide(String contrasenia, String hash) {
        return BCrypt.verifyer().verify(contrasenia.toCharArray(), hash).verified;
    }
}
