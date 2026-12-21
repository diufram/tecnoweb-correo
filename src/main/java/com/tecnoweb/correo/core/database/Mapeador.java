package com.tecnoweb.correo.core.database;

import java.sql.ResultSet;
import java.sql.SQLException;

@FunctionalInterface
public interface Mapeador<T> {
    T mapear(ResultSet fila) throws SQLException;
}
