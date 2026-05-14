package com.tecnoweb.correo.roles;

import java.lang.reflect.Field;

public class RoleDTO {

    private String id;
    private String nombre;
    private String descripcion;

    public RoleDTO() {
        this.id = null;
        this.nombre = null;
        this.descripcion = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidNombre() {
        return nombre != null && !nombre.trim().isEmpty();
    }

    public boolean isValidDescripcion() {
        // descripción puede ser null o vacía, así que siempre válida
        return true;
    }

    public boolean isValidCreate() {
        boolean valid = true;
        if (!isValidNombre()) {
            System.out.println("NOMBRE inválido");
            valid = false;
        }
        return valid;
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (nombre != null && nombre.trim().isEmpty()) {
            System.out.println("NOMBRE no debe estar vacío");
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
        } else if (type.equals(Long.class)) {
            return Long.valueOf(value);
        }
        throw new IllegalArgumentException("Tipo no soportado: " + type);
    }

    public String[][] RoleToMatriz() {
        String[][] matriz = new String[2][3]; // 2 filas: encabezado + datos; 3 columnas: ID, NOMBRE, DESCRIPCIÓN

        // Encabezados
        matriz[0] = new String[]{
            "ID", "NOMBRE", "DESCRIPCIÓN"
        };

        // Datos (convertir valores a String)
        matriz[1][0] = this.id != null ? this.id.toString() : "";
        matriz[1][1] = this.nombre != null ? this.nombre : "";
        matriz[1][2] = this.descripcion != null ? this.descripcion : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return "RoleDTO{"
                + "id=" + id
                + ", nombre='" + nombre + '\''
                + ", descripcion='" + descripcion + '\''
                + '}';
    }
}
