package com.tecnoweb.correo.usuarios;

import java.lang.reflect.Field;

public class UsuarioDTO {

    private String id;
    private String nombres;
    private String apellidos;
    private String email;
    private String password;

    public UsuarioDTO() {
        this.id = null;
        this.nombres = null;
        this.apellidos = null;
        this.email = null;
        this.password = null;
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

    public boolean isValidPassword() {
        return password != null && !password.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidNombres() && isValidApellidos() && isValidEmail() && isValidPassword();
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
        if (password != null && password.trim().isEmpty()) {
            System.out.println("Password no debe estar vacío");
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
    public String[][] UsuarioToMatriz() {
        String[][] matriz = new String[2][5]; // encabezado + datos

        matriz[0] = new String[]{"ID", "NOMBRES", "APELLIDOS", "EMAIL", "PASSWORD"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.nombres != null ? this.nombres : "";
        matriz[1][2] = this.apellidos != null ? this.apellidos : "";
        matriz[1][3] = this.email != null ? this.email : "";
        matriz[1][4] = this.password != null ? this.password : "";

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

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return "UsuarioDTO{"
                + "id='" + id + '\''
                + ", nombres='" + nombres + '\''
                + ", apellidos='" + apellidos + '\''
                + ", email='" + email + '\''
                + ", password='" + password + '\''
                + '}';
    }
}
