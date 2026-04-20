package com.example.wordgen.controller;

import com.example.wordgen.dto.FieldMappingDto;
import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.entity.TemplateFieldMapping;
import com.example.wordgen.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    @GetMapping
    public List<DocumentTemplate> list() {
        return templateService.listAll();
    }

    @PostMapping
    public ResponseEntity<DocumentTemplate> create(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String intentKeywords,
            @RequestParam(required = false) MultipartFile file) throws Exception {
        return ResponseEntity.ok(templateService.create(name, description, intentKeywords, file));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DocumentTemplate> update(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String intentKeywords,
            @RequestParam(required = false) MultipartFile file) throws Exception {
        return ResponseEntity.ok(templateService.update(id, name, description, intentKeywords, file));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        templateService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/fields")
    public ResponseEntity<Map<String, Object>> getFields(@PathVariable Long id) {
        List<String> variables = templateService.getTemplateVariables(id);
        return ResponseEntity.ok(Map.of("variables", variables));
    }

    // ---- 字段映射 ----

    @GetMapping("/{id}/mappings")
    public List<TemplateFieldMapping> getMappings(@PathVariable Long id) {
        return templateService.getMappings(id);
    }

    @PostMapping("/{id}/mappings")
    public ResponseEntity<TemplateFieldMapping> addMapping(
            @PathVariable Long id,
            @RequestBody FieldMappingDto dto) {
        return ResponseEntity.ok(templateService.saveMapping(id, dto));
    }

    @PutMapping("/mappings/{mappingId}")
    public ResponseEntity<TemplateFieldMapping> updateMapping(
            @PathVariable Long mappingId,
            @RequestBody FieldMappingDto dto) {
        dto.setId(mappingId);
        return ResponseEntity.ok(templateService.updateMapping(mappingId, dto));
    }

    @DeleteMapping("/mappings/{mappingId}")
    public ResponseEntity<Void> deleteMapping(@PathVariable Long mappingId) {
        templateService.deleteMapping(mappingId);
        return ResponseEntity.noContent().build();
    }
}
