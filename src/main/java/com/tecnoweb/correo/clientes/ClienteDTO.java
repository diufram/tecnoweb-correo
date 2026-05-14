
package com.tecnoweb.correo.clientes;

import java.lang.reflect.Field;

public class ClienteDTO {

    private String id;
    private String nombres;
    private String apellidos;
    private String email;
    private String nit;

    public ClienteDTO() {
        this.id = null;
        this.nombres = null;
        this.apellidos = null;
        this.email = null;
        this.nit = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidNombres() {
        return nombres != null && !nombres.trim().isEmpty();
    }

    public boolean isValidApellidos() {
        return apellidos != null && !apellidos.trim().isEmpty();
    }

    public boolean isValidEmail() {
        return email != null && !email.trim().isEmpty();
    }

    public boolean isValidNit() {
        return nit != null && !nit.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidNombres() && isValidApellidos() && isValidEmail() && isValidNit();
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (nombres != null && nombres.trim().isEmpty()) {
            System.out.println("Nombres no deben estar vacíos");
            return false;
        }
        if (apellidos != null && apellidos.trim().isEmpty()) {
            System.out.println("Apellidos no deben estar vacíos");
            return false;
        }
        if (email != null && email.trim().isEmpty()) {
            System.out.println("Email no debe estar vacío");
            return false;
        }
        if (nit != null && nit.trim().isEmpty()) {
            System.out.println("NIT no debe estar vacío");
            return false;
        }
        return true;
    }

    // ======== REFLEXIÓN DINÁMICA ========
    public void setAttribute(String attributeName, String value) {
        try {
            Field field = this.getClass().getDeclaredField(attributeName);
            field.setAccessible(true);
            field.set(this, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            System.out.println("Error al asignar el atributo: " + attributeName);
            e.printStackTrace();
        }
    }

    // ======== MATRIZ PARA INTERFAZ ========
    public String[][] ClienteToMatriz() {
        String[][] matriz = new String[2][5]; // encabezado + datos; 5 columnas

        matriz[0] = new String[]{"ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.nombres != null ? this.nombres : "";
        matriz[1][2] = this.apellidos != null ? this.apellidos : "";
        matriz[1][3] = this.email != null ? this.email : "";
        matriz[1][4] = this.nit != null ? this.nit : "";

        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getNit() {
        return nit;
    }

    public void setNit(String nit) {
        this.nit = nit;
    }

    @Override
    public String toString() {
        return "ClienteDTO{"
                + "id='" + id + '\''
                + ", nombres='" + nombres + '\''
                + ", apellidos='" + apellidos + '\''
                + ", email='" + email + '\''
                + ", nit='" + nit + '\''
                + '}';
    }
}
