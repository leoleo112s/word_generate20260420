package com.example.wordgen.service;

import com.example.wordgen.dto.GenerateRequest;
import com.example.wordgen.dto.GenerateResponse;
import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.repository.DocumentTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    @Value("${app.download-base-url}")
    private String downloadBaseUrl;

    private final DocumentTemplateRepository templateRepository;
    private final DocumentRenderService renderService;

    /**
     * 主流程：根据 intentKey 匹配模板，将 Dify 传入的 data 直接渲染为文档
     */
    public GenerateResponse generate(GenerateRequest request) {
        DocumentTemplate template = resolveTemplate(request.getIntentKey());
        if (template == null) {
            return GenerateResponse.error("未找到匹配的文档模板，intentKey: " + request.getIntentKey());
        }
        if (template.getTemplateFilePath() == null || !new File(template.getTemplateFilePath()).exists()) {
            return GenerateResponse.error("模板文件不存在，请重新上传模板文件");
        }

        Map<String, Object> renderData = request.getData() != null ? request.getData() : new HashMap<>();

        try {
            String outputPath = renderService.render(template.getTemplateFilePath(), renderData, request.getIntentKey());
            String fileName = new File(outputPath).getName();
            String downloadUrl = downloadBaseUrl + "/api/files/" + fileName;
            return GenerateResponse.ok(downloadUrl, fileName);
        } catch (Exception e) {
            log.error("文档渲染失败", e);
            return GenerateResponse.error("文档渲染失败: " + e.getMessage());
        }
    }

    /**
     * 根据 intentKey 在所有模板的 intent_keywords 中匹配（精确优先，模糊兜底）
     */
    private DocumentTemplate resolveTemplate(String intentKey) {
        if (intentKey == null || intentKey.isBlank()) return null;
        List<DocumentTemplate> all = templateRepository.findAll();
        for (DocumentTemplate t : all) {
            if (t.getIntentKeywords() == null) continue;
            for (String kw : t.getIntentKeywords().split("[,，\\s]+")) {
                if (intentKey.equalsIgnoreCase(kw.trim())) return t;
            }
        }
        for (DocumentTemplate t : all) {
            if (t.getIntentKeywords() != null
                    && t.getIntentKeywords().toLowerCase().contains(intentKey.toLowerCase())) {
                return t;
            }
        }
        return null;
    }
}
