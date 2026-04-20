package com.example.wordgen.service;

import com.example.wordgen.dto.FieldMappingDto;
import com.example.wordgen.entity.ApiConfig;
import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.entity.TemplateFieldMapping;
import com.example.wordgen.repository.ApiConfigRepository;
import com.example.wordgen.repository.DocumentTemplateRepository;
import com.example.wordgen.repository.TemplateFieldMappingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {

    @Value("${app.upload-dir}")
    private String uploadDir;

    private final DocumentTemplateRepository templateRepository;
    private final TemplateFieldMappingRepository mappingRepository;
    private final ApiConfigRepository apiConfigRepository;
    private final DocumentRenderService renderService;

    public List<DocumentTemplate> listAll() {
        return templateRepository.findAll();
    }

    public DocumentTemplate getById(Long id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("模板不存在: " + id));
    }

    @Transactional
    public DocumentTemplate create(String name, String description, String intentKeywords, MultipartFile file) throws IOException {
        DocumentTemplate template = new DocumentTemplate();
        template.setName(name);
        template.setDescription(description);
        template.setIntentKeywords(intentKeywords);

        if (file != null && !file.isEmpty()) {
            String filePath = saveFile(file);
            template.setTemplateFilePath(filePath);
        }

        return templateRepository.save(template);
    }

    @Transactional
    public DocumentTemplate update(Long id, String name, String description, String intentKeywords, MultipartFile file) throws IOException {
        DocumentTemplate template = getById(id);
        template.setName(name);
        template.setDescription(description);
        template.setIntentKeywords(intentKeywords);

        if (file != null && !file.isEmpty()) {
            String filePath = saveFile(file);
            template.setTemplateFilePath(filePath);
        }

        return templateRepository.save(template);
    }

    @Transactional
    public void delete(Long id) {
        templateRepository.deleteById(id);
    }

    public List<String> getTemplateVariables(Long id) {
        DocumentTemplate template = getById(id);
        if (template.getTemplateFilePath() == null) {
            return List.of();
        }
        return renderService.parseTemplateVariables(template.getTemplateFilePath());
    }

    // ---------- 字段映射 ----------

    public List<TemplateFieldMapping> getMappings(Long templateId) {
        return mappingRepository.findByTemplateId(templateId);
    }

    @Transactional
    public TemplateFieldMapping saveMapping(Long templateId, FieldMappingDto dto) {
        TemplateFieldMapping mapping;
        if (dto.getId() != null) {
            mapping = mappingRepository.findById(dto.getId())
                    .orElse(new TemplateFieldMapping());
        } else {
            mapping = new TemplateFieldMapping();
        }

        DocumentTemplate template = getById(templateId);
        mapping.setTemplate(template);
        mapping.setFieldName(dto.getFieldName());
        mapping.setApiPathParams(dto.getApiPathParams());
        mapping.setResponseJsonPath(dto.getResponseJsonPath());
        mapping.setDefaultValue(dto.getDefaultValue());
        mapping.setFieldType(dto.getFieldType() != null ? dto.getFieldType() : "TEXT");
        mapping.setStaticValue(dto.getStaticValue());

        if (dto.getApiConfigId() != null) {
            ApiConfig apiConfig = apiConfigRepository.findById(dto.getApiConfigId())
                    .orElseThrow(() -> new IllegalArgumentException("API 配置不存在: " + dto.getApiConfigId()));
            mapping.setApiConfig(apiConfig);
        } else {
            mapping.setApiConfig(null);
        }

        return mappingRepository.save(mapping);
    }

    @Transactional
    public TemplateFieldMapping updateMapping(Long mappingId, FieldMappingDto dto) {
        TemplateFieldMapping existing = mappingRepository.findById(mappingId)
                .orElseThrow(() -> new IllegalArgumentException("字段映射不存在: " + mappingId));
        return saveMapping(existing.getTemplate().getId(), dto);
    }

    @Transactional
    public void deleteMapping(Long mappingId) {
        mappingRepository.deleteById(mappingId);
    }

    private String saveFile(MultipartFile file) throws IOException {
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf('.'))
                : ".docx";
        String fileName = UUID.randomUUID() + ext;
        String filePath = Paths.get(uploadDir, fileName).toString();
        file.transferTo(new File(filePath));
        log.info("模板文件已保存: {}", filePath);
        return filePath;
    }
}
