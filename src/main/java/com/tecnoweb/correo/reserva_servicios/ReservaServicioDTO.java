
package com.tecnoweb.correo.reserva_servicios;

import java.lang.reflect.Field;

public class ReservaServicioDTO {

    private String id;
    private String reserva_id;
    private String servicio_id;

    public ReservaServicioDTO() {
        this.id = null;
        this.reserva_id = null;
        this.servicio_id = null;
    }

    // ======== VALIDACIONES ========

    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidReservaId() {
        return reserva_id != null && !reserva_id.trim().isEmpty();
    }

    public boolean isValidServicioId() {
        return servicio_id != null && !servicio_id.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidReservaId() && isValidServicioId();
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (reserva_id != null && reserva_id.trim().isEmpty()) {
            System.out.println("El campo reserva_id no debe estar vacío");
            return false;
        }
        if (servicio_id != null && servicio_id.trim().isEmpty()) {
            System.out.println("El campo servicio_id no debe estar vacío");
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
        } else if (type.equals(Integer.class)) {
            return Integer.valueOf(value);
        } else if (type.equals(Boolean.class)) {
            return Boolean.valueOf(value);
        }
        throw new IllegalArgumentException("Tipo no soportado: " + type);
    }

    // ======== MATRIZ PARA INTERFAZ ========

    public String[][] ReservaServicioToMatriz() {
        String[][] matriz = new String[2][3]; // encabezado + datos; 3 columnas

        matriz[0] = new String[]{"ID", "RESERVA_ID", "SERVICIO_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.reserva_id != null ? this.reserva_id : "";
        matriz[1][2] = this.servicio_id != null ? this.servicio_id : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getReserva_id() {
        return reserva_id;
    }

    public void setReserva_id(String reserva_id) {
        this.reserva_id = reserva_id;
    }

    public String getServicio_id() {
        return servicio_id;
    }

    public void setServicio_id(String servicio_id) {
        this.servicio_id = servicio_id;
    }

    @Override
    public String toString() {
        return "ReservaServicioDTO{" +
                "id='" + id + '\'' +
                ", reserva_id='" + reserva_id + '\'' +
                ", servicio_id='" + servicio_id + '\'' +
                '}';
    }
}
