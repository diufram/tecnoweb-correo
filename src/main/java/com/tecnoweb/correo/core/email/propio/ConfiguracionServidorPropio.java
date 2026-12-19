package com.tecnoweb.correo.core.email.propio;

import java.util.function.Function;

public record ConfiguracionServidorPropio(
        String servidor,
        String correo,
        String usuario,
        String contrasenia,
        int puertoPop3,
        int puertoSmtp) {
    public static ConfiguracionServidorPropio desde(Function<String, String> entorno) {
        return new ConfiguracionServidorPropio(
                entorno.apply("MAIL_HOST"),
                entorno.apply("MAIL_EMAIL"),
                entorno.apply("MAIL_USER"),
                entorno.apply("MAIL_PASS"),
                Integer.parseInt(entorno.apply("MAIL_PORT_POP3")),
                Integer.parseInt(entorno.apply("MAIL_PORT_SMTP")));
    }
}
