package com.tecnoweb.correo.core.dto;

public final class Limites {
    public static final int NOMBRE_PERSONA_MIN = 2;
    public static final int NOMBRE_PERSONA_MAX = 50;
    public static final int CORREO_MIN = 5;
    public static final int CORREO_MAX = 100;
    public static final int CONTRASENIA_MIN = 6;
    public static final int CONTRASENIA_MAX = 50;
    public static final int NOMBRE_CATEGORIA_MIN = 3;
    public static final int NOMBRE_CATEGORIA_MAX = 50;
    public static final int ASUNTO_MIN = 5;
    public static final int ASUNTO_MAX = 100;
    public static final int TEXTO_MIN = 5;
    public static final int TEXTO_MAX = 500;
    public static final int ESTADO_MAX = 20;
    public static final long ID_MIN = 1;

    private Limites() {
    }
}
