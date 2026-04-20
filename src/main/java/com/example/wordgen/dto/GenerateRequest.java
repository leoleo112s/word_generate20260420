package com.example.wordgen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

@Data
public class GenerateRequest {

    /**
     * Dify 识别出的意图标识，用于匹配文档模板
     */
    @NotBlank(message = "intentKey 不能为空")
    private String intentKey;

    /**
     * 文档所需全部字段值，key 与模板 {{变量名}} 一一对应，由 Dify 负责保证字段名匹配
     */
    private Map<String, Object> data;
}
