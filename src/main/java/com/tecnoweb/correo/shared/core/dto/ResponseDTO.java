package com.tecnoweb.correo.shared.core.dto;

public class ResponseDTO {

    private String title;
    private String[][] data;
    private String error;

    public ResponseDTO(String title, String[][] data, String error) {
        this.title = title;
        this.data = data;
        this.error = error;
    }

    public ResponseDTO() {

    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String[][] getData() {
        return data;
    }

    public void setData(String[][] data) {
        this.data = data;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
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
