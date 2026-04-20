package com.example.wordgen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

@Data
public class GenerateRequest {

    /**
     * Dify 识别出的意图标识，用于匹配模板
     */
    @NotBlank(message = "intentKey 不能为空")
    private String intentKey;

    /**
     * 业务参数，传给业务 API 时作为查询参数（支持占位符替换）
     */
    private Map<String, String> params;
}
