package com.example.wordgen.service;

import com.example.wordgen.entity.TemplateFieldMapping;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataTransformService {

    private final ObjectMapper objectMapper;

    /**
     * 将字段映射配置中的 apiPathParams JSON 解析为 Map，并替换占位符 ${key}
     */
    public Map<String, String> resolveApiParams(String apiPathParamsJson, Map<String, String> inputParams) {
        Map<String, String> result = new HashMap<>();
        if (apiPathParamsJson == null || apiPathParamsJson.isBlank()) {
            return result;
        }
        try {
            Map<?, ?> raw = objectMapper.readValue(apiPathParamsJson, Map.class);
            raw.forEach((k, v) -> {
                String value = v.toString();
                if (inputParams != null) {
                    for (Map.Entry<String, String> entry : inputParams.entrySet()) {
                        value = value.replace("${" + entry.getKey() + "}", entry.getValue());
                    }
                }
                result.put(k.toString(), value);
            });
        } catch (Exception e) {
            log.warn("解析 apiPathParams 失败: {}", e.getMessage());
        }
        return result;
    }

    /**
     * 用 JSONPath 从 API 响应 JSON 中提取字段值
     */
    public Object extractValue(String jsonResponse, TemplateFieldMapping mapping) {
        if (jsonResponse == null || jsonResponse.isBlank()) {
            return mapping.getDefaultValue();
        }

        // 如果配置了静态值直接返回
        if (mapping.getStaticValue() != null && !mapping.getStaticValue().isBlank()) {
            return mapping.getStaticValue();
        }

        String jsonPath = mapping.getResponseJsonPath();
        if (jsonPath == null || jsonPath.isBlank()) {
            return mapping.getDefaultValue();
        }

        try {
            Object value = JsonPath.read(jsonResponse, jsonPath);
            if (value == null) {
                return mapping.getDefaultValue();
            }
            return value;
        } catch (PathNotFoundException e) {
            log.debug("JSONPath '{}' 未找到，使用默认值", jsonPath);
            return mapping.getDefaultValue();
        } catch (Exception e) {
            log.warn("JSONPath 提取失败 '{}': {}", jsonPath, e.getMessage());
            return mapping.getDefaultValue();
        }
    }

    /**
     * 将提取到的值转换为 poi-tl 需要的格式（目前支持 TEXT / LIST）
     */
    public Object toPOITLValue(Object rawValue, String fieldType) {
        if (rawValue == null) {
            return "";
        }
        return rawValue.toString();
    }
}
