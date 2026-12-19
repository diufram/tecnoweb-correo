package com.tecnoweb.correo.core.validacion;


import com.tecnoweb.correo.core.validacion.reglas.FormatoCorreo;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class Validador {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    private final Map<String, String> erroresPorCampo = new LinkedHashMap<>();

    @SafeVarargs
    public final String texto(String campo, Object valor, Regla<String>... reglas) {
        if (valor != null && !(valor instanceof String)) {
            return rechazar(campo, "debe ser un texto entre comillas");
        }
        return aplicar(campo, (String) valor, reglas);
    }

    @SafeVarargs
    public final String correo(String campo, Object valor, Regla<String>... reglas) {
        String texto = texto(campo, valor, reglas);
        return texto == null ? null : aplicar(campo, texto, new FormatoCorreo());
    }

    @SafeVarargs
    public final Long numero(String campo, Object valor, Regla<Long>... reglas) {
        if (valor != null && !(valor instanceof Long)) {
            return rechazar(campo, "debe ser un número entero");
        }
        return aplicar(campo, (Long) valor, reglas);
    }

    @SafeVarargs
    public final Boolean booleano(String campo, Object valor, Regla<Boolean>... reglas) {
        if (valor != null && !(valor instanceof Boolean)) {
            return rechazar(campo, "debe ser true o false");
        }
        return aplicar(campo, (Boolean) valor, reglas);
    }

    @SafeVarargs
    public final LocalDate fecha(String campo, Object valor, Regla<LocalDate>... reglas) {
        if (valor == null) {
            return aplicar(campo, null, reglas);
        }
        return convertirFecha(campo, valor).map(fecha -> aplicar(campo, fecha, reglas)).orElse(null);
    }

    public void verificar() {
        if (!erroresPorCampo.isEmpty()) {
            throw new ErrorValidacion(erroresPorCampo);
        }
    }

    private Optional<LocalDate> convertirFecha(String campo, Object valor) {
        try {
            return Optional.of(LocalDate.parse((String) valor, FORMATO_FECHA));
        } catch (DateTimeParseException | ClassCastException ex) {
            rechazar(campo, "debe ser una fecha válida con formato yyyy-MM-dd");
            return Optional.empty();
        }
    }

    @SafeVarargs
    private <T> T aplicar(String campo, T valor, Regla<T>... reglas) {
        for (Regla<T> regla : reglas) {
            Optional<String> error = regla.validar(valor);
            if (error.isPresent()) {
                return rechazar(campo, error.get());
            }
        }
        return valor;
    }

    private <T> T rechazar(String campo, String mensaje) {
        erroresPorCampo.putIfAbsent(campo, mensaje);
        return null;
    }
}
