
package com.tecnoweb.correo.ticket;

import java.lang.reflect.Field;

/**
 *
 * @author isais
 */
public class TicketsDTO {

    private String id;
    private String nro;
    private String detalles;
    private String estado;
    private String reserva_id;

    public TicketsDTO() {
        this.id = null;
        this.nro = null;
        this.detalles = null;
        this.estado = null;
        this.reserva_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidNro() {
        return nro != null && !nro.trim().isEmpty();
    }

    public boolean isValidDetalles() {
        return detalles != null && !detalles.trim().isEmpty();
    }
    
    public boolean isValidEstado() {
        return estado != null && !estado.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidNro() && isValidDetalles() && isValidEstado();
    }
    
    public boolean isValidReservaId()
    {
        return reserva_id != null;
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (nro != null && nro.trim().isEmpty()) {
            System.out.println("Número no debe estar vacío");
            return false;
        }
        if (detalles != null && detalles.trim().isEmpty()) {
            System.out.println("Detalles no deben estar vacíos");
            return false;
        }
        if (estado != null && estado.trim().isEmpty()) {
            System.out.println("estado no deben estar vacíos");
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
        }
        throw new IllegalArgumentException("Tipo no soportado: " + type);
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] TicketsToMatriz() {
        String[][] matriz = new String[2][5]; // encabezado + datos; 3 columnas

        matriz[0] = new String[]{"ID", "NRO", "DETALLES", "ESTADO", "RESERVA_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.nro != null ? this.nro : "";
        matriz[1][2] = this.detalles != null ? this.detalles : "";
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

    public String getNro() {
        return nro;
    }

    public void setNro(String nro) {
        this.nro = nro;
    }

    public String getDetalles() {
        return detalles;
    }
    
    public String getReservaId()
    {
        return reserva_id;
    }

    public void setDetalles(String detalles) {
        this.detalles = detalles;
    }
    
    public void setReservaId(String reserva_id)
    {
        this.reserva_id = reserva_id;
    }
    
    public void setEstado(String estado) {
        this.estado = estado;
    }
    
    public String getEstado()
    {
        return estado;
    }
    
    @Override
    public String toString() {
        return "TicketsDTO{" +
                "id='" + id + '\'' +
                ", nro='" + nro + '\'' +
                ", detalles='" + detalles + '\'' +
                ", estado='" + estado + '\'' +
                ", reserva_id='" + reserva_id + '\'' +
                '}';
    }
}

