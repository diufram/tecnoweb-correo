package com.tecnoweb.correo.dato.User.dto;

import java.lang.reflect.Field;

public class UserDTO {

    private String id;
    private String ci;
    private String nombres;
    private String apellidos;
    private String email;
    private String password;
    private Boolean estado;
    private Long rol_id;
    

    public UserDTO() {
        this.id = null;
        this.ci = null;
        this.nombres = null;
        this.apellidos = null;
        this.email = null;
        this.password = null;
        this.estado = true;
        this.rol_id = null;
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }
    
    public boolean isValidCi() {
        return ci != null && !ci.trim().isEmpty();
    }

    public boolean isValidNombres() {
        return nombres != null && !nombres.trim().isEmpty();
    }

    public boolean isValidApellidos() {
        return apellidos != null && !apellidos.trim().isEmpty();
    }

    public boolean isValidEmail() {
        return email != null && !email.trim().isEmpty()
                && email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    public boolean isValidPassword() {
        return password != null && !password.trim().isEmpty() && password.length() >= 4;
    }

    public boolean isValidRolId() {
        return rol_id != null && rol_id > 0;
    }

    public boolean isValidEstado() {
        return estado != null;
    }

    public boolean isValidCreate() {
        boolean b = true;

        if (!isValidCi()) {
            System.out.println("Ci inválido");
            b = false;
        }
        
        if (!isValidNombres()) {
            System.out.println("NOMBRES inválido");
            b = false;
        }

        if (!isValidApellidos()) {
            System.out.println("APELLIDOS inválido");
            b = false;
        }

        if (!isValidEmail()) {
            System.out.println("EMAIL inválido");
            b = false;
        }

        if (!isValidPassword()) {
            System.out.println("PASSWORD inválido");
            b = false;
        }

        if (!isValidRolId()) {
            System.out.println("ROL_ID inválido");
            b = false;
        }

        return b;
    }

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        
        if (ci != null && ci.trim().isEmpty()) {
            System.out.println("CI no debe estar vacío");
            return false;
        }
        
        if (nombres != null && nombres.trim().isEmpty()) {
            System.out.println("NOMBRES no debe estar vacío");
            return false;
        }

        if (apellidos != null && apellidos.trim().isEmpty()) {
            System.out.println("APELLIDOS no debe estar vacío");
            return false;
        }

        if (email != null && !isValidEmail()) {
            System.out.println("EMAIL inválido");
            return false;
        }

        if (password != null && !isValidPassword()) {
            System.out.println("PASSWORD inválido");
            return false;
        }

        if (rol_id != null && rol_id <= 0) {
            System.out.println("ROL_ID inválido");
            return false;
        }

        return true;
    }

    // ======== MÉTODOS DINÁMICOS ========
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

    private Object convertToFieldType(Class<?> fieldType, String value) {
        if (fieldType.equals(String.class)) {
            return value;
        } else if (fieldType.equals(Long.class)) {
            return Long.valueOf(value);
        } else if (fieldType.equals(Boolean.class)) {
            return Boolean.valueOf(value);
        }
        throw new IllegalArgumentException("Tipo de campo no soportado: " + fieldType);
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCi() {
        return ci;
    }

    public void setCi(String ci) {
        this.ci = ci;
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

    public Long getRol_id() {
        return rol_id;
    }

    public void setRol_id(Long rol_id) {
        this.rol_id = rol_id;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }
    
    public String[][] UserToMatriz() {
    String[][] matriz = new String[2][8]; // 2 filas: encabezado + datos; 8 columnas = atributos

    // Encabezados
    matriz[0] = new String[] {
        "ID", "CI", "NOMBRES", "APELLIDOS", "EMAIL", "PASSWORD", "ROL_ID", "ESTADO"
    };

    // Datos (convertir valores a String)
    matriz[1][0] = this.id != null ? this.id : "";
    matriz[1][1] = this.ci != null ? this.ci : "";
    matriz[1][2] = this.nombres != null ? this.nombres : "";
    matriz[1][3] = this.apellidos != null ? this.apellidos : "";
    matriz[1][4] = this.email != null ? this.email : "";
    matriz[1][5] = this.password != null ? this.password : "";
    matriz[1][6] = this.rol_id != null ? this.rol_id.toString() : "";
    matriz[1][7] = this.estado != null ? this.estado.toString() : "";

    return matriz;
}


    @Override
    public String toString() {
        return "UserDTO{"
                + "id='" + id + '\''
                + ", ci='" + ci + '\''
                + ", nombres='" + nombres + '\''
                + ", apellido='" + apellidos + '\''
                + ", email='" + email + '\''
                + ", password='" + password + '\''
                + ", rol_id=" + rol_id
                + ", estado=" + estado
                + '}';
    }
}
