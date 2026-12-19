package com.tecnoweb.correo.core.seguridad;

public enum RolSistema {
    DIRECTOR("DIR", "Dirige el sistema: administra usuarios, categorías, prioridades y asignaciones.", true),
    TECNICO("TEC", "Atiende los tickets de soporte que se le asignan.", true),
    DOCENTE("DOC", "Docente que solicita soporte.", false),
    ESTUDIANTE("EST", "Estudiante que solicita soporte.", false),
    VISITANTE("VIS", "Visitante que consulta al bot sin cuenta propia.", false);

    private final String codigo;
    private final String descripcion;
    private final boolean interno;

    RolSistema(String codigo, String descripcion, boolean interno) {
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.interno = interno;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public boolean esInterno() {
        return interno;
    }
}
