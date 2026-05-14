package com.tecnoweb.correo.avances;

import java.lang.reflect.Field;

/**
 *
 * @author isais
 */
public class AvanceDTO {

    private String id;
    private String notas;
    private String foto;
    private String estado;
    private String reserva_id;

    public AvanceDTO() {
        this.id = null;
        this.notas = null;
        this.foto = null;
        this.estado = null;
        this.reserva_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidNotas() {
        return notas != null && !notas.trim().isEmpty();
    }

    public boolean isValidFoto() {
        return foto != null && !foto.trim().isEmpty();
    }

    public boolean isValidEstado() {
        return estado != null;
    }

    public boolean isValidCreate() {
        return isValidNotas() && isValidFoto();
    }
    
    public boolean isValidReservaId()
    {
        return this.reserva_id != null;
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (notas != null && notas.trim().isEmpty()) {
            System.out.println("Notas no deben estar vacías");
            return false;
        }
        if (foto != null && foto.trim().isEmpty()) {
            System.out.println("Foto no debe estar vacía");
            return false;
        }
        return true;
    }

    // ======== REFLEXIÓN DINÁMICA ========
    public void setAttribute(String attributeName, String value) {
        try {
            Field field = this.getClass().getDeclaredField(attributeName);
            field.setAccessible(true);
            Object convertedValue = convertToFieldType(field.getType(), value);
            field.set(this, convertedValue);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            System.out.println("Error al asignar el atributo: " + attributeName);
            e.printStackTrace();
        }
    }

    private Object convertToFieldType(Class<?> type, String value) {
        if (type.equals(String.class)) {
            return value;
        } else if (type.equals(Boolean.class)) {
            return Boolean.valueOf(value);
        }
        throw new IllegalArgumentException("Tipo no soportado: " + type);
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] AvanceToMatriz() {
        String[][] matriz = new String[2][5]; // encabezado + datos; 4 columnas

        matriz[0] = new String[]{"ID", "NOTAS", "FOTO", "ESTADO", "RESERVA_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.notas != null ? this.notas : "";
        matriz[1][2] = this.foto != null ? this.foto : "";
        matriz[1][3] = this.estado != null ? this.estado : "";
        matriz[1][4] = this.reserva_id != null ? this.reserva_id : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNotas() {
        return notas;
    }

    public void setNotas(String notas) {
        this.notas = notas;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
    
    public void setReservaId(String reserva_id)
    {
        this.reserva_id = reserva_id;
    }
    
    public String getReservaId()
    {
        return this.reserva_id;
    }
    
    @Override
    public String toString() {
        return "AvanceDTO{" +
                "id='" + id + '\'' +
                ", notas='" + notas + '\'' +
                ", foto='" + foto + '\'' +
                ", estado=" + estado +
                '}';
    }
}
