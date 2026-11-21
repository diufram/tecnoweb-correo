package com.tecnoweb.correo.core.dto;

import java.util.Map;

public class RespuestaDTO {

    private String title;
    private String[][] data;
    private String error;
    private String inlineImageBase64;
    private String inlineImageContentId;
    private Map<String, String> summaryFields;
    private String sectionSubtitle;

    public RespuestaDTO(String title, String[][] data, String error) {
        this.title = title;
        this.data = data;
        this.error = error;
    }

    public RespuestaDTO() {

    }

    public String getTitulo() {
        return title;
    }

    public void setTitulo(String title) {
        this.title = title;
    }

    public String[][] getDatos() {
        return data;
    }

    public void setDatos(String[][] data) {
        this.data = data;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getImagenEnLineaBase64() {
        return inlineImageBase64;
    }

    public void setImagenEnLineaBase64(String inlineImageBase64) {
        this.inlineImageBase64 = inlineImageBase64;
    }

    public String getIdContenidoImagen() {
        return inlineImageContentId;
    }

    public void setIdContenidoImagen(String inlineImageContentId) {
        this.inlineImageContentId = inlineImageContentId;
    }

    public boolean tieneImagenEnLinea() {
        return inlineImageBase64 != null && !inlineImageBase64.isBlank()
                && inlineImageContentId != null && !inlineImageContentId.isBlank();
    }

    public Map<String, String> getCamposResumen() {
        return summaryFields;
    }

    public void setCamposResumen(Map<String, String> summaryFields) {
        this.summaryFields = summaryFields;
    }

    public String getSubtituloSeccion() {
        return sectionSubtitle;
    }

    public void setSubtituloSeccion(String sectionSubtitle) {
        this.sectionSubtitle = sectionSubtitle;
    }

    public String matrizToString() {
        String data = "";
        for (int i = 0; i < this.data.length; i++) {
            for (int j = 0; j < this.data[i].length - 1; j++) {
                data = data + (this.data[i][j] == null ? " - " : this.data[i][j]) + ", ";
            }
            data = data + (this.data[i][this.data[i].length - 1] == null ? " - " : this.data[i][this.data[i].length - 1]) + "\n";
        }
        return data;
    }
}
