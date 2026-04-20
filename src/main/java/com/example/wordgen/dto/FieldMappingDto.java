package com.example.wordgen.dto;

import lombok.Data;

@Data
public class FieldMappingDto {

    private Long id;
    private String fieldName;
    private Long apiConfigId;
    private String apiPathParams;
    private String responseJsonPath;
    private String defaultValue;
    private String fieldType;
    private String staticValue;
}
