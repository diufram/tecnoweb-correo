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
        String[] atributos = splitAttributes(this.parameters[1]);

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
        String[] atributos = splitAttributes(this.parameters[1]);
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
        String[] atributos = splitAttributes(this.parameters[1]);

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
        String[] atributos = splitAttributes(this.parameters[1]);
        String[][] atributosValor = new String[atributos.length][2];
        String atrv = "[\n";
        for (int i = 0; i < atributosValor.length; i++) {
            String[] av = atributos[i].split("=", 2);
            atrv = atrv + "[atributo: " + av[0] + ", valor: " + (av.length > 1 ? av[1] : "") + "]\n";
        }
        atrv = atrv + "]";
        return atrv;
    }

    private static String[] splitAttributes(String value) {
        java.util.List<String> attributes = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        int bracketDepth = 0;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '[') {
                bracketDepth++;
            } else if (ch == ']' && bracketDepth > 0) {
                bracketDepth--;
            }

            if (ch == ',' && bracketDepth == 0) {
                attributes.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        attributes.add(current.toString());
        return attributes.toArray(new String[0]);
    }
}
