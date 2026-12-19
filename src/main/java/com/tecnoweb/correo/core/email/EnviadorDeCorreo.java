package com.tecnoweb.correo.core.email;

public interface EnviadorDeCorreo {
    ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml);
}
