package com.example.wordgen.service;

import com.example.wordgen.dto.GenerateRequest;
import com.example.wordgen.dto.GenerateResponse;
import com.example.wordgen.entity.ApiConfig;
import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.entity.TemplateFieldMapping;
import com.example.wordgen.repository.DocumentTemplateRepository;
import com.example.wordgen.repository.TemplateFieldMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    @Value("${app.download-base-url}")
    private String downloadBaseUrl;

    @Value("${app.output-dir}")
    private String outputDir;

    private final DocumentTemplateRepository templateRepository;
    private final TemplateFieldMappingRepository mappingRepository;
    private final DataFetchService dataFetchService;
    private final DataTransformService dataTransformService;
    private final DocumentRenderService renderService;

    /**
     * 主流程：根据 intentKey 匹配模板，拉取数据，渲染文档
     */
    public GenerateResponse generate(GenerateRequest request) {
        // 1. 根据 intentKey 匹配模板
        DocumentTemplate template = resolveTemplate(request.getIntentKey());
        if (template == null) {
            return GenerateResponse.error("未找到匹配的文档模板，intentKey: " + request.getIntentKey());
        }
        if (template.getTemplateFilePath() == null || !new File(template.getTemplateFilePath()).exists()) {
            return GenerateResponse.error("模板文件不存在，请重新上传模板文件");
        }

        // 2. 加载字段映射
        List<TemplateFieldMapping> mappings = mappingRepository.findByTemplateId(template.getId());

        // 3. 构建 poi-tl renderData
        Map<String, Object> renderData = new HashMap<>();
        // 缓存同一 API 配置的响应，避免重复调用
        Map<Long, String> apiResponseCache = new HashMap<>();

        for (TemplateFieldMapping mapping : mappings) {
            try {
                Object value;

                if (mapping.getStaticValue() != null && !mapping.getStaticValue().isBlank()) {
                    // 静态固定值
                    value = mapping.getStaticValue();
                } else if (mapping.getApiConfig() != null) {
                    // 调用业务 API 获取数据
                    ApiConfig apiConfig = mapping.getApiConfig();
                    Long cacheKey = apiConfig.getId();

                    String jsonResponse = apiResponseCache.computeIfAbsent(cacheKey, k -> {
                        Map<String, String> resolvedParams = dataTransformService.resolveApiParams(
                                mapping.getApiPathParams(), request.getParams());
                        return dataFetchService.fetchData(apiConfig, resolvedParams);
                    });

                    Object rawValue = dataTransformService.extractValue(jsonResponse, mapping);
                    value = dataTransformService.toPOITLValue(rawValue, mapping.getFieldType());
                } else {
                    value = mapping.getDefaultValue() != null ? mapping.getDefaultValue() : "";
                }

                renderData.put(mapping.getFieldName(), value);
            } catch (Exception e) {
                log.warn("字段 '{}' 数据获取失败，使用默认值: {}", mapping.getFieldName(), e.getMessage());
                renderData.put(mapping.getFieldName(),
                        mapping.getDefaultValue() != null ? mapping.getDefaultValue() : "");
            }
        }

        // 4. 渲染文档
        try {
            String outputPath = renderService.render(template.getTemplateFilePath(), renderData, template.getName());
            String fileName = new File(outputPath).getName();
            String downloadUrl = downloadBaseUrl + "/api/files/" + fileName;
            return GenerateResponse.ok(downloadUrl, fileName);
        } catch (Exception e) {
            log.error("文档渲染失败", e);
            return GenerateResponse.error("文档渲染失败: " + e.getMessage());
        }
    }

    /**
     * 根据 intentKey 在所有模板的 intent_keywords 中匹配
     */
    private DocumentTemplate resolveTemplate(String intentKey) {
        if (intentKey == null || intentKey.isBlank()) {
            return null;
        }
        List<DocumentTemplate> all = templateRepository.findAll();
        for (DocumentTemplate t : all) {
            if (t.getIntentKeywords() == null) continue;
            String[] keywords = t.getIntentKeywords().split("[,，\\s]+");
            for (String kw : keywords) {
                if (intentKey.equalsIgnoreCase(kw.trim())) {
                    return t;
                }
            }
        }
        // 模糊匹配兜底
        for (DocumentTemplate t : all) {
            if (t.getIntentKeywords() != null
                    && t.getIntentKeywords().toLowerCase().contains(intentKey.toLowerCase())) {
                return t;
            }
        }
        return null;
    }
}
