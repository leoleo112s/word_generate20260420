package com.example.wordgen.service;

import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.repository.DocumentTemplateRepository;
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
            template.setTemplateFilePath(saveFile(file));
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
            template.setTemplateFilePath(saveFile(file));
        }
        return templateRepository.save(template);
    }

    @Transactional
    public void delete(Long id) {
        templateRepository.deleteById(id);
    }

    public List<String> getTemplateVariables(Long id) {
        DocumentTemplate template = getById(id);
        if (template.getTemplateFilePath() == null) return List.of();
        return renderService.parseTemplateVariables(template.getTemplateFilePath());
    }

    private String saveFile(MultipartFile file) throws IOException {
        File dir = Paths.get(uploadDir).toAbsolutePath().toFile();
        if (!dir.exists()) dir.mkdirs();
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.')) : ".docx";
        File dest = new File(dir, UUID.randomUUID() + ext);
        file.transferTo(dest.getAbsoluteFile());
        log.info("模板文件已保存: {}", dest.getAbsolutePath());
        return dest.getAbsolutePath();
    }
}
