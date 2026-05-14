
package com.tecnoweb.correo.servicios;

import java.lang.reflect.Field;

/**
 *
 * @author isais
 */
public class ServicioDTO {
    
    private String id;
    private String nombre;
    private String detalles;
    private Double precio;

    public ServicioDTO() {
        this.nombre = null;
        this.detalles = null;
        this.precio = null;
    }

    // ======== VALIDACIONES ========
    
    public  boolean isValidId()
    {
        return id != null && !id.trim().isEmpty();
    }
    
    public boolean isValidNombre() {
        return nombre != null && !nombre.trim().isEmpty();
    }

    public boolean isValidDetalles() {
        return detalles != null && !detalles.trim().isEmpty();
    }

    public boolean isValidPrecio() {
        return precio != null && precio >= 0;
    }

    public boolean isValidCreate() {
        return isValidNombre() && isValidDetalles() && isValidPrecio();
    }

    public boolean isValidUpdate() {
        if (nombre != null && nombre.trim().isEmpty()) {
            System.out.println("Nombre no debe estar vacío");
            return false;
        }
        if (detalles != null && detalles.trim().isEmpty()) {
            System.out.println("Detalles no deben estar vacíos");
            return false;
        }
        if (precio != null && precio < 0) {
            System.out.println("Precio inválido");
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
        } else if (type.equals(Double.class)) {
            return Double.valueOf(value);
        }
        throw new IllegalArgumentException("Tipo no soportado: " + type);
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] ServicioToMatriz() {
        String[][] matriz = new String[2][4]; // encabezado + datos; 3 columnas

        matriz[0] = new String[]{"ID", "NOMBRE", "DETALLES", "PRECIO"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.nombre != null ? this.nombre : "";
        matriz[1][2] = this.detalles != null ? this.detalles : "";
        matriz[1][3] = this.precio != null ? this.precio.toString() : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    
    public String getId()
    {
        return id;
    }
    
    public String getNombre() {
        return nombre;
    }
    
    public void setId(String id)
    {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDetalles() {
        return detalles;
    }

    public void setDetalles(String detalles) {
        this.detalles = detalles;
    }

    public Double getPrecio() {
        return precio;
    }

    public void setPrecio(Double precio) {
        this.precio = precio;
    }

    @Override
    public String toString() {
        return "ServicioDTO{" +
                "id='" + id + '\'' +
                ", nombre='" + nombre + '\'' +
                ", detalles='" + detalles + '\'' +
                ", precio=" + precio +
                '}';
    }
}
