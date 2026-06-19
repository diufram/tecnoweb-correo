package com.tecnoweb.correo.shared.core.dto;

public class CommandDTO {

    private String command;
    private String[] parameters;

    public CommandDTO(String command, String[] parameters) {
        this.command = command;
        this.parameters = parameters;
    }

    public String getCommand() {
        return command;
    }

    public String[] getParameters() {
        return parameters;
    }

    public String getParametersToString() {
        String parametros = "[";
        for (int i = 0; i < this.parameters.length - 1; i++) {
            parametros = parametros + this.parameters[i] + ", ";
        }
        parametros = parametros + this.parameters[this.parameters.length - 1] + "]";
        return parametros;
    }

    public String getNameTable() {
        String tabla = this.parameters[0];
        return tabla;
    }

    public String[] getAttributesName() {
        if (this.parameters == null || this.parameters.length < 2 || this.parameters[1] == null || this.parameters[1].isBlank()) {
            return new String[0];
        }
        String[] atributos = this.parameters[1].split(",");

        for (int i = 0; i < atributos.length; i++) {
            String[] parts = atributos[i].split("=", 2);
            atributos[i] = parts[0];
        }
        return atributos;
    }

    public String[][] getAttributesValue() {
        if (this.parameters == null || this.parameters.length < 2 || this.parameters[1] == null || this.parameters[1].isBlank()) {
            return new String[0][0];
        }
        String[] atributos = this.parameters[1].split(",");
        String[][] atributosValor = new String[atributos.length][2];

        for (int i = 0; i < atributosValor.length; i++) {
            String[] av = atributos[i].split("=", 2);
            atributosValor[i][0] = av[0];
            atributosValor[i][1] = av.length > 1 ? av[1] : "";
        }
        return atributosValor;
    }

    public String getAttributesNameToString() {
        if (this.parameters == null || this.parameters.length < 2 || this.parameters[1] == null || this.parameters[1].isBlank()) {
            return "";
        }
        String atr = "";
        String[] atributos = this.parameters[1].split(",");

        for (int i = 0; i < atributos.length - 1; i++) {
            atr = atr + atributos[i].split("=", 2)[0] + ", ";
        }
        atr = atr + atributos[atributos.length - 1].split("=", 2)[0];
        return atr;
    }

    public String getAttributesValueToString() {
        if (this.parameters == null || this.parameters.length < 2 || this.parameters[1] == null || this.parameters[1].isBlank()) {
            return "[]";
        }
        String[] atributos = this.parameters[1].split(",");
        String[][] atributosValor = new String[atributos.length][2];
        String atrv = "[\n";
        for (int i = 0; i < atributosValor.length; i++) {
            String[] av = atributos[i].split("=", 2);
            atrv = atrv + "[atributo: " + av[0] + ", valor: " + (av.length > 1 ? av[1] : "") + "]\n";
        }
        atrv = atrv + "]";
        return atrv;
    }
}
