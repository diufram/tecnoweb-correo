package com.tecnoweb.correo.core.comandos;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class AnalizadorLexico {
    private static final String FORMA_ESPERADA = "El asunto debe tener la forma COMANDO[clave=valor, ...]. "
            + "Envía HELP[] para ver los comandos disponibles.";
    private static final String VALORES_ADMITIDOS = "Usa \"texto\", 123, 1.5, true/false, 2026-12-01, [1,2] o @cuerpo.";
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private AnalizadorLexico() {
    }

    static Comando leer(String asunto, String cuerpo) {
        if (asunto == null || asunto.isBlank()) {
            throw new ErrorComando("El asunto está vacío. Se esperaba COMANDO[clave=valor, ...] o HELP[].");
        }
        return new Lector(asunto, cuerpo).leerComando();
    }

    private static final class Lector {
        private final String texto;
        private final String cuerpo;
        private int posicion;

        Lector(String texto, String cuerpo) {
            this.texto = texto;
            this.cuerpo = cuerpo;
        }

        Comando leerComando() {
            saltarEspacios();
            String nombre = leerNombre();
            saltarEspacios();
            if (!consumir('[')) {
                throw new ErrorComando(FORMA_ESPERADA);
            }
            Map<String, Object> parametros = leerParametros(nombre);
            leerFinal();
            return new Comando(nombre, parametros);
        }

        private String leerNombre() {
            int inicio = posicion;
            if (posicion >= texto.length() || !esLetra(texto.charAt(posicion))) {
                throw new ErrorComando("El asunto debe empezar con el nombre del comando, por ejemplo HELP[].");
            }
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            return texto.substring(inicio, posicion).toUpperCase(Locale.ROOT);
        }

        private Map<String, Object> leerParametros(String comando) {
            Map<String, Object> parametros = new LinkedHashMap<>();
            saltarEspacios();
            if (consumir(']')) {
                return parametros;
            }
            while (true) {
                saltarEspacios();
                String clave = leerClave();
                saltarEspacios();
                if (!consumir('=')) {
                    throw new ErrorComando("Después de '" + clave + "' se esperaba '='. "
                            + "Los parámetros se escriben clave=valor.");
                }
                saltarEspacios();
                Object valor = leerValor(clave, comando);
                if (parametros.putIfAbsent(clave, valor) != null) {
                    throw new ErrorComando("El parámetro '" + clave + "' está repetido.");
                }
                saltarEspacios();
                char delimitador = actual(comando);
                posicion++;
                if (delimitador == ']') {
                    return parametros;
                }
                if (delimitador != ',') {
                    throw new ErrorComando("Después del valor de '" + clave + "' se esperaba ',' o ']' y se "
                            + "encontró '" + delimitador + "' (posición " + (posicion - 1) + "). Revisa que cada "
                            + "texto tenga sus comillas y que los parámetros estén separados por comas.");
                }
            }
        }

        private String leerClave() {
            int inicio = posicion;
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            if (inicio == posicion) {
                throw new ErrorComando("Se esperaba el nombre de un parámetro en la posición " + posicion
                        + ", por ejemplo ci=\"1234567\".");
            }
            return texto.substring(inicio, posicion).toLowerCase(Locale.ROOT);
        }

        private Object leerValor(String clave, String comando) {
            char inicial = actual(comando);
            if (inicial == ',' || inicial == ']') {
                throw new ErrorComando("El parámetro '" + clave + "' no tiene valor.");
            }
            if (inicial == '"') {
                return leerTexto();
            }
            if (inicial == '[') {
                return leerLista(clave, comando);
            }
            if (inicial == '@') {
                return leerCuerpo(clave);
            }
            if (Character.isDigit(inicial) || inicial == '-') {
                return leerNumeroOFecha();
            }
            if (esLetra(inicial)) {
                return leerBooleano();
            }
            throw new ErrorComando("Valor no válido en la posición " + posicion + ". " + VALORES_ADMITIDOS);
        }

        private Object leerCuerpo(String clave) {
            int inicio = posicion;
            posicion++;
            int inicioPalabra = posicion;
            while (posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion))) {
                posicion++;
            }
            if (!"cuerpo".equalsIgnoreCase(texto.substring(inicioPalabra, posicion))) {
                throw new ErrorComando("Valor no válido '" + texto.substring(inicio, posicion)
                        + "' en la posición " + inicio + ". El único valor con @ es @cuerpo.");
            }
            if (cuerpo == null || cuerpo.isBlank()) {
                throw new ErrorComando("El parámetro '" + clave + "' usa @cuerpo, pero el correo no tiene texto "
                        + "en el cuerpo.");
            }
            return cuerpo.trim();
        }

        private List<Object> leerLista(String clave, String comando) {
            posicion++;
            saltarEspacios();
            List<Object> elementos = new ArrayList<>();
            if (consumir(']')) {
                return List.of();
            }
            while (true) {
                saltarEspacios();
                elementos.add(leerElementoDeLista(clave, comando));
                saltarEspacios();
                char delimitador = actual(comando);
                posicion++;
                if (delimitador == ']') {
                    return List.copyOf(elementos);
                }
                if (delimitador != ',') {
                    throw new ErrorComando("En la lista de '" + clave + "' se esperaba ',' o ']' y se encontró '"
                            + delimitador + "' (posición " + (posicion - 1) + ").");
                }
            }
        }

        private Object leerElementoDeLista(String clave, String comando) {
            char inicial = actual(comando);
            Object elemento;
            if (inicial == '"') {
                elemento = leerTexto();
            } else if (Character.isDigit(inicial) || inicial == '-') {
                elemento = leerNumeroOFecha();
            } else {
                throw new ErrorComando("Elemento no válido en la lista de '" + clave + "' en la posición "
                        + posicion + ". Una lista lleva números o textos entre comillas.");
            }
            return verificarUnSoloTipo(clave, elemento);
        }

        private Object verificarUnSoloTipo(String clave, Object elemento) {
            if (elemento instanceof LocalDate) {
                throw new ErrorComando("La lista de '" + clave + "' solo admite números o textos, no fechas.");
            }
            return elemento;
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

        private Object leerNumeroOFecha() {
            int inicio = posicion;
            while (posicion < texto.length() && esCaracterDeNumero(texto.charAt(posicion))) {
                posicion++;
            }
            String token = texto.substring(inicio, posicion);
            boolean sigueTexto = posicion < texto.length() && esCaracterDeNombre(texto.charAt(posicion));
            if (sigueTexto) {
                throw new ErrorComando("Número no válido en la posición " + inicio
                        + ". Los textos van entre comillas \"...\".");
            }
            if (token.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return convertirFecha(token);
            }
            if (token.matches("-?\\d+")) {
                return convertirEntero(token, inicio);
            }
            if (token.matches("-?\\d+\\.\\d+")) {
                return Double.parseDouble(token);
            }
            throw new ErrorComando("Número no válido '" + token + "' en la posición " + inicio
                    + ". Usa 123, 1.5 o una fecha 2026-12-01.");
        }

        private Object convertirFecha(String token) {
            try {
                return LocalDate.parse(token, FORMATO_FECHA);
            } catch (DateTimeParseException ex) {
                throw new ErrorComando("Fecha no válida '" + token + "'. Usa yyyy-MM-dd con una fecha que exista.");
            }
        }

        private Object convertirEntero(String token, int inicio) {
            try {
                return Long.parseLong(token);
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
                    + inicio + ". Los textos van entre comillas \"...\".");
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

        private char actual(String comando) {
            if (posicion >= texto.length()) {
                throw new ErrorComando("Falta cerrar ']' en el comando '" + comando + "'.");
            }
            return texto.charAt(posicion);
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

        private static boolean esLetra(char caracter) {
            return (caracter >= 'a' && caracter <= 'z') || (caracter >= 'A' && caracter <= 'Z');
        }

        private static boolean esCaracterDeNombre(char caracter) {
            return esLetra(caracter) || Character.isDigit(caracter) || caracter == '_';
        }

        private static boolean esCaracterDeNumero(char caracter) {
            return Character.isDigit(caracter) || caracter == '-' || caracter == '.';
        }
    }
}
