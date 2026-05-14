/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.presentacion;

/**
 *
 * @author USER
 */
public class UserPresentation {

    private String listUser;
    private String listAtrUser;
    private String insertUser;
    private String updateUser;
    private String showUser;
    private String deleteUser;

    public UserPresentation() {
        listUser = "subject=LIST[users];&body=Listar usuario";
        listAtrUser = "subject=LIST[users:id,ci,nombres,apellidos,email,password,estado,rol_id];&body=Listar usuario por atributo";
        insertUser = "subject=INSERT[users:ci=string,nombres=string,apellidos=string,email=string,password=string,rol_id=number];&body=Insertar usuario";
        updateUser = "subject=UPDATE[users:id=number,ci=string,nombres=string,apellidos=string,email=string,password=string,estado=true,rol_id=number];&body=Actualizar usuario";
        showUser = "subject=SHOW[users:id=number];&body=Mostrar usuario";
        deleteUser = "subject=DELETE[users:id=number];&body=Eliminar usuario";
    }

    public String listarUserHTML(String title, String[][] dato) {
        String listar = "<div style=\"background-color:#fdf7f0; font-family:Arial,sans-serif; color:#4b3b2f; padding:20px;\">"
                + "  <div style=\"text-align:center; padding-bottom:20px;\">"
                + "    <h1 style=\"color:#e67e22; margin:0;\">" + title + "</h1>"
                + "  </div>"
                + "  <div style=\"text-align:center; margin-bottom:25px;\">"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + listUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Listar</a>"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + listAtrUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Listar por atributo</a>"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + insertUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Insertar</a>"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + updateUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Actualizar</a>"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + showUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Mostrar</a>"
                + "    <a href='mailto:grupo10sc@tecnoweb.org.bo?" + deleteUser + "' style=\"display:inline-block; background-color:#e67e22; color:#fff; text-decoration:none; padding:8px 18px; border-radius:6px; margin:5px; font-weight:bold;\">Eliminar</a>"
                + "  </div>"
                + "  <table style=\"width:100%; border-collapse:collapse; border:1px solid #ddd;\">"
                + "    <thead>"
                + "      <tr style=\"background-color:#e67e22; color:white;\">";
        for (int j = 0; j < dato[0].length; j++) {
            listar += "<th style=\"padding:10px; border:1px solid #ddd; text-align:left;\">" + dato[0][j] + "</th>";
        }
        listar += "      </tr>"
                + "    </thead>"
                + "    <tbody>";
        for (int i = 1; i < dato.length; i++) {
            listar += "<tr style=\"background-color:" + (i % 2 == 0 ? "#fff" : "#f9f3ec") + ";\">";
            for (int j = 0; j < dato[i].length; j++) {
                listar += "<td style=\"padding:10px; border:1px solid #ddd;\">" + dato[i][j] + "</td>";
            }
            listar += "</tr>";
        }
        listar += "    </tbody>"
                + "  </table>"
                + "</div>";

        return listar;
    }

}
