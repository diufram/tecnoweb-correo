/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.presupuestos;

import java.lang.reflect.Field;

/**
 *
 * @author isais
 */
public class PresupuestoDTO {

    private String id;
    private String detalles;
    private Double monto;
    private String telefono;
    private String email;
    private String servicio_id;
 
    
    public PresupuestoDTO() {
        this.id = null;
        this.detalles = null;
        this.monto = null;
        this.telefono = null;
        this.email = null;
        this.servicio_id = null;
        
    }

    // ======== VALIDACIONES ========
    public boolean isValidId() {
        return id != null && !id.trim().isEmpty();
    }

    public boolean isValidDetalles() {
        return detalles != null && !detalles.trim().isEmpty();
    }

    public boolean isValidMonto() {
        return monto != null && monto >= 0;
    }
    
    public boolean isValidTelefono() {
        return telefono != null && !telefono.trim().isEmpty();
    }
    
    public boolean isValidEmail() {
        return email != null && !email.trim().isEmpty();
    }

    public boolean isValidCreate() {
        return isValidDetalles() && isValidMonto() && isValidTelefono() && isValidEmail();
    }
    
    public boolean isValidServicioId()
    {
        return this.servicio_id != null;
    }
    
    

    public boolean isValidUpdate() {
        if (!isValidId()) {
            System.out.println("ID inválido");
            return false;
        }
        if (detalles != null && detalles.trim().isEmpty()) {
            System.out.println("Detalles no deben estar vacíos");
            return false;
        }
        if (monto != null && monto < 0) {
            System.out.println("Monto inválido");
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
    public String[][] PresupuestoToMatriz() {
        String[][] matriz = new String[2][6]; // encabezado + datos; 3 columnas

        matriz[0] = new String[]{"ID", "DETALLES", "MONTO", "TELEFONO", "EMAIL", "SERVICIO_ID"};

        matriz[1][0] = this.id != null ? this.id : "";
        matriz[1][1] = this.detalles != null ? this.detalles : "";
        matriz[1][2] = this.monto != null ? this.monto.toString() : "";
        matriz[1][3] = this.telefono != null ? this.telefono : "";
        matriz[1][4] = this.email != null ? this.email : "";
        matriz[1][5] = this.servicio_id != null ? this.servicio_id : "";
        return matriz;
    }

    // ======== GETTERS & SETTERS ========
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDetalles() {
        return detalles;
    }

    public void setDetalles(String detalles) {
        this.detalles = detalles;
    }

    public Double getMonto() {
        return monto;
    }

    public void setMonto(Double monto) {
        this.monto = monto;
    }
    
    public void setServicio(String servicio_id)
    {
        this.servicio_id = servicio_id;
    }
    
    public String getServicio()
    {
        return servicio_id;
    }
    
    public void setTelefono(String telefono)
    {
        this.telefono = telefono;
    }
    
    public String getTelefono()
    {
        return telefono;
    }
    
    public void setEmail(String email)
    {
        this.email = email;
    }
    
    public String getEmail()
    {
        return email;
    }

    @Override
    public String toString() {
        return "PresupuestoDTO{" +
                "id='" + id + '\'' +
                ", detalles='" + detalles + '\'' +
                ", monto=" + monto +
                ", telefono=" + telefono +
                ", email=" + email +
                ", servicio_id=" + servicio_id +
                '}';
    }
}
