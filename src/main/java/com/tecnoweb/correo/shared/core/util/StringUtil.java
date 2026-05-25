package com.tecnoweb.correo.shared.core.util;

public class StringUtil {
    public static String safe(String v) {
        return v == null ? "" : v;
    }
    public static String getValue(String[][] attrsVals, String key) {
        if (attrsVals == null) return null;
        for (String[] av : attrsVals) if (av != null && av.length > 1 && key.equalsIgnoreCase(av[0])) return av[1];
        return null;
    }
}
