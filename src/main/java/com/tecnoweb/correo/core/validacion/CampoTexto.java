package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.validacion.reglas.FormatoCorreo;
import com.tecnoweb.correo.core.validacion.reglas.Longitud;
import com.tecnoweb.correo.core.validacion.reglas.Patron;
import com.tecnoweb.correo.core.validacion.reglas.SoloLetras;
import com.tecnoweb.correo.core.validacion.reglas.SoloNumeros;
import java.util.ArrayList;
import java.util.List;

public final class CampoTexto extends CampoValidable<String, CampoTexto> {
    private final boolean esCorreo;
    private final List<Regla<String>> otrasReglas = new ArrayList<>();
    private Integer minimoDeCaracteres;
    private Integer maximoDeCaracteres;

    CampoTexto(Validador validador, String nombre, Object valorCrudo, boolean esCorreo) {
        super(validador, nombre, valorCrudo);
        this.esCorreo = esCorreo;
    }

    public CampoTexto minCaracteres(int minimo) {
        minimoDeCaracteres = minimo;
        return this;
    }

    public CampoTexto maxCaracteres(int maximo) {
        maximoDeCaracteres = maximo;
        return this;
    }

    public CampoTexto soloLetras() {
        otrasReglas.add(new SoloLetras());
        return this;
    }

    public CampoTexto soloNumeros() {
        otrasReglas.add(new SoloNumeros());
        return this;
    }

    public CampoTexto patron(String expresion, String mensaje) {
        otrasReglas.add(new Patron(expresion, mensaje));
        return this;
    }

    @Override
    CampoTexto este() {
        return this;
    }

    @Override
    String convertir(Object valorCrudo) {
        if (!(valorCrudo instanceof String texto)) {
            throw new TipoInvalido("debe ser un texto entre comillas");
        }
        return texto;
    }

    @Override
    List<Regla<String>> reglas() {
        List<Regla<String>> reglas = new ArrayList<>();
        if (minimoDeCaracteres != null || maximoDeCaracteres != null) {
            reglas.add(new Longitud(minimoDeCaracteres, maximoDeCaracteres));
        }
        reglas.addAll(otrasReglas);
        if (esCorreo) {
            reglas.add(new FormatoCorreo());
        }
        return reglas;
    }
}
