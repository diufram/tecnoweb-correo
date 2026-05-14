/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.dato;

/**
 *
 * @author USER
 */
public class MessageDTO {
    //private String nombre;
    private String correo;
    private String asunto;

    public MessageDTO(String correo, String asunto) {
       // this.nombre = nombre;
        this.correo = correo;
        this.asunto = asunto;
    }

   /* public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }*/

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String asunto) {
        this.asunto = asunto;
    }
}
