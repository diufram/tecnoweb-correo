package com.tecnoweb.correo.core.dto;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public class ComandoDTO {
    private static final Pattern FORMATO_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String comando;
    private final List<ValorParametro> valores;
    private final String remitente;

    public ComandoDTO(String comando, List<ValorParametro> valores) {
        this(comando, valores, null);
    }

    public ComandoDTO(String comando, List<ValorParametro> valores, String remitente) {
        this.comando = comando.trim().toUpperCase(Locale.ROOT);
        this.valores = List.copyOf(valores);
        this.remitente = remitente;
    }

    public String getComando() {
        return comando;
    }

    public List<ValorParametro> getValores() {
        return valores;
    }

    public String getRemitente() {
        return remitente;
    }

    public ComandoDTO conRemitente(String remitente) {
        return new ComandoDTO(comando, valores, remitente);
    }

    public void verificarCantidad(int maximo) {
        if (valores.size() > maximo) {
            throw new ErrorComando("Se esperaban como máximo " + maximo + " valores y llegaron "
                    + valores.size() + ".");
        }
    }

    public Campo campo(int posicion, String nombre) {
        boolean enviado = posicion < valores.size() && !valores.get(posicion).esVacio();
        return new Campo(nombre, enviado ? valores.get(posicion) : null);
    }

    @Override
    public String toString() {
        return comando + valores;
    }

    public static final class Campo {
        private final String nombre;
        private final ValorParametro valor;

        private Campo(String nombre, ValorParametro valor) {
            this.nombre = nombre;
            this.valor = valor;
        }

        public String texto() {
            return exigir(opcional().texto());
        }

        public String correo() {
            return exigir(opcional().correo());
        }

        public long entero() {
            return exigir(opcional().entero());
        }

        public boolean booleano() {
            return exigir(opcional().booleano());
        }

        public CampoOpcional opcional() {
            return new CampoOpcional(nombre, valor);
        }

        private <T> T exigir(Optional<T> dato) {
            return dato.orElseThrow(() -> new ErrorComando("El campo '" + nombre + "' es obligatorio."));
        }
    }

    public static final class CampoOpcional {
        private final String nombre;
        private final ValorParametro valor;

        private CampoOpcional(String nombre, ValorParametro valor) {
            this.nombre = nombre;
            this.valor = valor;
        }

        public Optional<String> texto() {
            return Optional.ofNullable(valor).map(dato -> {
                if (dato.getTipo() != TipoParametro.TEXTO) {
                    throw new ErrorComando("El campo '" + nombre + "' debe ser un texto entre comillas.");
                }
                return dato.getValorCrudo();
            });
        }

        public Optional<String> correo() {
            return texto().map(texto -> {
                if (!FORMATO_CORREO.matcher(texto).matches()) {
                    throw new ErrorComando("El campo '" + nombre + "' debe ser un correo válido.");
                }
                return texto;
            });
        }

        public Optional<Long> entero() {
            return Optional.ofNullable(valor).map(dato -> {
                try {
                    if (dato.getTipo() != TipoParametro.ENTERO) {
                        throw new NumberFormatException();
                    }
                    return Long.parseLong(dato.getValorCrudo());
                } catch (NumberFormatException ex) {
                    throw new ErrorComando("El campo '" + nombre + "' debe ser un número entero.");
                }
            });
        }

        public Optional<Boolean> booleano() {
            return Optional.ofNullable(valor).map(dato -> {
                if (dato.getTipo() != TipoParametro.BOOLEANO) {
                    throw new ErrorComando("El campo '" + nombre + "' debe ser true o false.");
                }
                return Boolean.valueOf(dato.getValorCrudo());
            });
        }
    }
}
