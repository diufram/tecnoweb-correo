package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.dto.ValorParametro;
import com.tecnoweb.correo.core.dto.TipoParametro;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/**
 * Tipos de campo que un comando puede recibir. Cada tipo sabe validar un valor y
 * redactar su mensaje de error (ver {@code docs/Comandos globales.md}).
 */
public enum TipoCampo {

    TEXTO("texto", TipoParametro.TEXTO, "debe ser un texto entre comillas"),
    ENTERO("entero", TipoParametro.ENTERO, "debe ser un número entero"),
    BOOLEANO("booleano", TipoParametro.BOOLEANO, "debe ser true o false"),
    FECHA("fecha", TipoParametro.TEXTO, "debe ser una fecha válida con formato yyyy-MM-dd"),
    FECHA_HORA("fecha_hora", TipoParametro.TEXTO,
            "debe ser una fecha y hora válidas con formato yyyy-MM-ddTHH:mm:ss"),
    CORREO("correo", TipoParametro.TEXTO, "debe ser un correo válido");

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter FORMATO_FECHA_HORA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String nombreUso;
    private final TipoParametro tipoLexico;
    private final String descripcionError;

    TipoCampo(String nombreUso, TipoParametro tipoLexico, String descripcionError) {
        this.nombreUso = nombreUso;
        this.tipoLexico = tipoLexico;
        this.descripcionError = descripcionError;
    }

    /** Nombre que se muestra en la línea {@code Uso:} de un comando. */
    public String nombreUso() {
        return nombreUso;
    }

    public boolean acepta(ValorParametro valor) {
        if (valor == null || valor.getTipo() != tipoLexico) {
            return false;
        }
        String texto = valor.getValorCrudo();
        return switch (this) {
            case ENTERO -> esEnteroLargo(texto);
            case FECHA -> parsea(texto, FORMATO_FECHA);
            case FECHA_HORA -> parsea(texto, FORMATO_FECHA_HORA);
            case CORREO -> FORMATO_CORREO.matcher(texto).matches();
            default -> true;
        };
    }

    public String mensaje(String campo) {
        return "El campo '" + campo + "' " + descripcionError + ".";
    }

    private static boolean esEnteroLargo(String texto) {
        try {
            Long.parseLong(texto);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private static boolean parsea(String texto, DateTimeFormatter formato) {
        try {
            formato.parse(texto);
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }
}
