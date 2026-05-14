
package com.tecnoweb.correo.reservas;

import java.lang.reflect.Field;

public class ReservaDTO {

    private String id;
    private String fecha;
    private String hora;
    private String estado;
    private String cliente_id;

    public ReservaDTO() {
        this.id = null;
        this.fecha = null;
        this.hora = null;
        this.estado = null;
        this.cliente_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidFecha() {
        return fecha != null && !fecha.trim().isEmpty();
    }

    public boolean isValidHora() {
        return hora != null && !hora.trim().isEmpty();
    }

    public boolean isValidEstado() {
        return estado != null;
    }

    public boolean isValidCreate() {
        return isValidFecha() && isValidHora();
    }
    
    public boolean isValidClientId()
    {
        return cliente_id  != null;
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (fecha != null && fecha.trim().isEmpty()) {
            System.out.println("Fecha no debe estar vacía");
            return false;
        }
        if (hora != null && hora.trim().isEmpty()) {
            System.out.println("Hora no debe estar vacía");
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
    public String[][] ReservaToMatriz() {
        String[][] matriz = new String[2][5]; // encabezado + datos; 4 columnas

        matriz[0] = new String[]{"ID", "FECHA", "HORA", "ESTADO", "CLIENTE_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.fecha != null ? this.fecha : "";
        matriz[1][2] = this.hora != null ? this.hora : "";
        matriz[1][3] = this.estado != null ? this.estado : "";
        matriz[1][4] = this.cliente_id != null ? this.cliente_id : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getHora() {
        return hora;
    }
    
    public String getClienteId()
    {
        return cliente_id;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
    
    public void setClienteId(String cliente_id)
    {
        this.cliente_id = cliente_id;
    }

    @Override
    public String toString() {
        return "ReservaDTO{" +
                "id='" + id + '\'' +
                ", fecha='" + fecha + '\'' +
                ", hora='" + hora + '\'' +
                ", estado=" + estado +
                ", cliente_id=" + cliente_id +
                '}';
    }
}
