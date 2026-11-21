package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.validacion.Parametros;

/** Lo que recibe el servicio de un comando: quién lo envió y sus parámetros ya validados. */
public record Solicitud(String remitente, Parametros parametros) {
}
