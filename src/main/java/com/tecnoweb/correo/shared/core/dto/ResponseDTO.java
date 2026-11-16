package com.tecnoweb.correo.shared.core.dto;

import java.util.Map;

public class ResponseDTO {

    private String title;
    private String[][] data;
    private String error;
    private String inlineImageBase64;
    private String inlineImageContentId;
    private Map<String, String> summaryFields;
    private String sectionSubtitle;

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

    public String getInlineImageBase64() {
        return inlineImageBase64;
    }

    public void setInlineImageBase64(String inlineImageBase64) {
        this.inlineImageBase64 = inlineImageBase64;
    }

    public String getInlineImageContentId() {
        return inlineImageContentId;
    }

    public void setInlineImageContentId(String inlineImageContentId) {
        this.inlineImageContentId = inlineImageContentId;
    }

    public boolean hasInlineImage() {
        return inlineImageBase64 != null && !inlineImageBase64.isBlank()
                && inlineImageContentId != null && !inlineImageContentId.isBlank();
    }

    public Map<String, String> getSummaryFields() {
        return summaryFields;
    }

    public void setSummaryFields(Map<String, String> summaryFields) {
        this.summaryFields = summaryFields;
    }

    public String getSectionSubtitle() {
        return sectionSubtitle;
    }

    public void setSectionSubtitle(String sectionSubtitle) {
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
