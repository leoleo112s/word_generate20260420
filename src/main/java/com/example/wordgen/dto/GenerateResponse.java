package com.example.wordgen.dto;

import lombok.Data;

@Data
public class GenerateResponse {

    private boolean success;
    private String downloadUrl;
    private String fileName;
    private String errorMessage;

    public static GenerateResponse ok(String downloadUrl, String fileName) {
        GenerateResponse r = new GenerateResponse();
        r.success = true;
        r.downloadUrl = downloadUrl;
        r.fileName = fileName;
        return r;
    }

    public static GenerateResponse error(String message) {
        GenerateResponse r = new GenerateResponse();
        r.success = false;
        r.errorMessage = message;
        return r;
    }
}
