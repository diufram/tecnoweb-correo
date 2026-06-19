package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import java.util.regex.Pattern;

public class Lexer {

    private final Pattern patronHelp;
    private final Pattern patronList;
    private final Pattern patronListAttributes;
    private final Pattern patronInsert;
    private final Pattern patronUpdate;
    private final Pattern patronShow;
    private final Pattern patronDelete;
    private final Pattern patronAtention;

    public Lexer() {
        this.patronHelp = Pattern.compile("^HELP\\[\\];$");
        this.patronList = Pattern.compile("^LIST\\[[a-zA-Z0-9_]+\\];$");
        this.patronListAttributes = Pattern.compile("^LIST\\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+(?:=[^;]+)?,)*[a-zA-Z0-9_]+(?:=[^;]+)?\\];$");
        this.patronInsert = Pattern.compile("^INSERT\\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+=[^;]+,)*[a-zA-Z0-9_]+=[^;]+\\];$");
        this.patronUpdate = Pattern.compile("^UPDATE\\[[a-zA-Z0-9_]+:(?:[a-zA-Z0-9_]+=[^;]+,)*[a-zA-Z0-9_]+=[^;]+\\];$");
        this.patronShow = Pattern.compile("^SHOW\\[[a-zA-Z0-9_]+:[a-zA-Z0-9_]+=\\w+\\];$");
        this.patronDelete = Pattern.compile("^DELETE\\[[a-zA-Z0-9_]+:[a-zA-Z0-9_]+=\\w+\\];$");
        this.patronAtention = Pattern.compile("^ATENTIONS\\[\\];$");
    }

    public CommandDTO analizarMensaje(String input) {
        String normalized = input == null ? "" : input.trim();
        if (!normalized.endsWith(";")) {
            normalized = normalized + ";";
        }

        if (patronHelp.matcher(normalized).matches()) {
            return new CommandDTO("HELP", null);
        } else if (patronAtention.matcher(normalized).matches()) {
            return new CommandDTO("ATENTIONS", null);
        } else if (patronList.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            return new CommandDTO("LIST", new String[]{tableName});
        } else if (patronListAttributes.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            String[] attributes = extractAttributes(normalized);
            return new CommandDTO("LIST", new String[]{tableName, String.join(",", attributes)});
        } else if (patronInsert.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            String[] keyValues = extractKeyValues(normalized);
            return new CommandDTO("INSERT", new String[]{tableName, String.join(",", keyValues)});
        } else if (patronUpdate.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            String[] keyValues = extractKeyValues(normalized);
            return new CommandDTO("UPDATE", new String[]{tableName, String.join(",", keyValues)});
        } else if (patronShow.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            String condition = extractCondition(normalized);
            return new CommandDTO("SHOW", new String[]{tableName, condition});
        } else if (patronDelete.matcher(normalized).matches()) {
            String tableName = extractTableName(normalized);
            String condition = extractCondition(normalized);
            return new CommandDTO("DELETE", new String[]{tableName, condition});
        } else {
            return new CommandDTO("ERROR", null);
        }
    }

    private String extractTableName(String input) {
        int start = input.indexOf('[') + 1;
        int end = input.indexOf(':') != -1 ? input.indexOf(':') : input.indexOf(']');
        return input.substring(start, end);
    }

    private String[] extractAttributes(String input) {
        int start = input.indexOf(':') + 1;
        int end = input.lastIndexOf(']');
        return splitAttributes(input.substring(start, end));
    }

    private String[] extractKeyValues(String input) {
        int start = input.indexOf(':') + 1;
        int end = input.lastIndexOf(']');
        return splitAttributes(input.substring(start, end));
    }

    private String[] splitAttributes(String value) {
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

    private String extractCondition(String input) {
        int start = input.indexOf(':') + 1;
        int end = input.lastIndexOf(']');
        return input.substring(start, end);
    }
}
