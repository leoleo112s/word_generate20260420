package com.example.wordgen.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "template_field_mapping")
public class TemplateFieldMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private DocumentTemplate template;

    /**
     * poi-tl 模板中的变量名，如 "userName"
     */
    @Column(name = "field_name", nullable = false, length = 100)
    private String fieldName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "api_config_id")
    private ApiConfig apiConfig;

    /**
     * 调用 API 时追加的查询参数，支持占位符 ${paramName}，JSON 格式
     * 示例：{"orderId": "${orderId}"}
     */
    @Column(name = "api_path_params", columnDefinition = "TEXT")
    private String apiPathParams;

    /**
     * JSONPath 表达式，从 API 响应中提取值，如 $.data.name
     */
    @Column(name = "response_json_path", length = 500)
    private String responseJsonPath;

    @Column(name = "default_value", length = 500)
    private String defaultValue;

    /**
     * TEXT / IMAGE / LIST
     */
    @Column(name = "field_type", length = 20)
    private String fieldType = "TEXT";

    /**
     * 静态固定值（当不需要 API 调用时直接使用此值）
     */
    @Column(name = "static_value", length = 1000)
    private String staticValue;
}
