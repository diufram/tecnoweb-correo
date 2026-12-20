package com.tecnoweb.correo.core.comandos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AnalizadorLexico {
    private static final String FORMA_ESPERADA = "El asunto debe tener la forma COMANDO[valor, ...]. "
            + "Envía AYUDA[*] para ver los comandos disponibles.";
    private static final String COMO_OMITIR_UN_CAMPO = "Para omitir un campo opcional déjalo vacío, "
            + "por ejemplo COMANDO[\"a\",,\"c\"].";

    private AnalizadorLexico() {
    }

    static Comando leer(String asunto) {
        if (asunto == null || asunto.isBlank()) {
            throw new ErrorComando("El asunto está vacío. Se esperaba COMANDO[valor, ...] o AYUDA[*].");
        }
        return new Lector(asunto).leerComando();
    }

    private static final class Lector {
        private final String texto;
        private int posicion;

        Lector(String texto) {
            this.texto = texto;
        }

        Comando leerComando() {
            saltarEspacios();
            String nombre = leerNombre();
            saltarEspacios();
            if (!consumir('[')) {
                throw new ErrorComando(FORMA_ESPERADA);
            }
            List<Object> valores = leerValores(nombre);
            leerFinal();
            return new Comando(nombre, valores);
        }

        private String leerNombre() {
            int inicio = posicion;
            if (posicion >= texto.length() || !esLetra(texto.charAt(posicion))) {
                throw new ErrorComando("El asunto debe empezar con el nombre del comando, por ejemplo AYUDA[*].");
            }
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            return texto.substring(inicio, posicion).toUpperCase(Locale.ROOT);
        }

        private List<Object> leerValores(String nombre) {
            saltarEspacios();
            if (consumir('*')) {
                saltarEspacios();
                esperar(']');
                return List.of();
            }
            if (consumir(']')) {
                return List.of();
            }
            List<Object> valores = new ArrayList<>();
            while (true) {
                saltarEspacios();
                valores.add(esDelimitador(actual(nombre)) ? null : leerValor());
                saltarEspacios();
                char delimitador = actual(nombre);
                posicion++;
                if (delimitador == ']') {
                    return valores;
                }
                if (delimitador != ',') {
                    throw new ErrorComando("Después del valor " + valores.size() + " se esperaba ',' o ']' y se "
                            + "encontró '" + delimitador + "' (posición " + (posicion - 1) + "). Revisa que cada "
                            + "texto tenga sus comillas y que los valores estén separados por comas.");
                }
            }
        }

        private Object leerValor() {
            char inicial = texto.charAt(posicion);
            if (inicial == '"') {
                return leerTexto();
            }
            if (Character.isDigit(inicial) || inicial == '-') {
                return leerEntero();
            }
            if (esLetra(inicial)) {
                return leerBooleano();
            }
            throw new ErrorComando("Valor no válido en la posición " + posicion
                    + ". Usa \"texto\", 123 o true/false.");
        }

        private Object leerTexto() {
            posicion++;
            StringBuilder valor = new StringBuilder();
            while (posicion < texto.length()) {
                char actual = texto.charAt(posicion);
                if (actual == '"') {
                    posicion++;
                    return valor.toString();
                }
                if (actual == '\\') {
                    valor.append(leerEscape());
                } else {
                    valor.append(actual);
                    posicion++;
                }
            }
            throw new ErrorComando("Falta cerrar las comillas de un texto.");
        }

        private char leerEscape() {
            if (posicion + 1 >= texto.length()) {
                throw new ErrorComando("Falta cerrar las comillas de un texto.");
            }
            char escapado = texto.charAt(posicion + 1);
            posicion += 2;
            return switch (escapado) {
                case 'n' -> '\n';
                case 't' -> '\t';
                case '"', '\\' -> escapado;
                default -> throw new ErrorComando("Secuencia de escape no válida '\\" + escapado + "'.");
            };
        }

        private Object leerEntero() {
            int inicio = posicion;
            if (texto.charAt(posicion) == '-') {
                posicion++;
            }
            int inicioDigitos = posicion;
            while (posicion < texto.length() && Character.isDigit(texto.charAt(posicion))) {
                posicion++;
            }
            boolean sinDigitos = posicion == inicioDigitos;
            boolean sigueTexto = posicion < texto.length()
                    && (texto.charAt(posicion) == '.' || esCaracterDeNombre(texto.charAt(posicion)));
            if (sinDigitos || sigueTexto) {
                throw new ErrorComando("Entero no válido en la posición " + inicio
                        + ". No se permiten decimales ni letras.");
            }
            try {
                return Long.parseLong(texto.substring(inicio, posicion));
            } catch (NumberFormatException ex) {
                throw new ErrorComando("Entero no válido en la posición " + inicio + ". Está fuera del rango permitido.");
            }
        }

        private Object leerBooleano() {
            int inicio = posicion;
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            String palabra = texto.substring(inicio, posicion).toLowerCase(Locale.ROOT);
            if (palabra.equals("true") || palabra.equals("false")) {
                return Boolean.valueOf(palabra);
            }
            throw new ErrorComando("Valor no válido '" + texto.substring(inicio, posicion) + "' en la posición "
                    + inicio + ". Los textos van entre comillas \"...\". " + COMO_OMITIR_UN_CAMPO);
        }

        private void leerFinal() {
            saltarEspacios();
            if (posicion < texto.length() && texto.charAt(posicion) == ';') {
                posicion++;
            }
            saltarEspacios();
            if (posicion < texto.length()) {
                throw new ErrorComando("Texto inesperado después de ']' en la posición " + posicion + ".");
            }
        }

        private char actual(String nombre) {
            if (posicion >= texto.length()) {
                throw new ErrorComando("Falta cerrar ']' en el comando '" + nombre + "'.");
            }
            return texto.charAt(posicion);
        }

        private void esperar(char esperado) {
            if (!consumir(esperado)) {
                throw new ErrorComando("Se esperaba '" + esperado + "' en la posición " + posicion + ".");
            }
        }

        private boolean consumir(char esperado) {
            if (posicion < texto.length() && texto.charAt(posicion) == esperado) {
                posicion++;
                return true;
            }
            return false;
        }

        private void saltarEspacios() {
            while (posicion < texto.length() && Character.isWhitespace(texto.charAt(posicion))) {
                posicion++;
            }
        }

        private static boolean esDelimitador(char caracter) {
            return caracter == ',' || caracter == ']';
        }

        private static boolean esLetra(char caracter) {
            return (caracter >= 'a' && caracter <= 'z') || (caracter >= 'A' && caracter <= 'Z');
        }

        private static boolean esCaracterDeNombre(char caracter) {
            return esLetra(caracter) || Character.isDigit(caracter) || caracter == '_';
        }
    }
}
