package com.example.wordgen.controller;

import com.example.wordgen.entity.ApiConfig;
import com.example.wordgen.repository.ApiConfigRepository;
import com.example.wordgen.service.DataFetchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/api-configs")
@RequiredArgsConstructor
public class ApiConfigController {

    private final ApiConfigRepository apiConfigRepository;
    private final DataFetchService dataFetchService;

    @GetMapping
    public List<ApiConfig> list() {
        return apiConfigRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<ApiConfig> create(@RequestBody ApiConfig config) {
        return ResponseEntity.ok(apiConfigRepository.save(config));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiConfig> update(@PathVariable Long id, @RequestBody ApiConfig config) {
        config.setId(id);
        return ResponseEntity.ok(apiConfigRepository.save(config));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        apiConfigRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<Map<String, Object>> test(@PathVariable Long id) {
        ApiConfig config = apiConfigRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("API 配置不存在: " + id));
        int statusCode = dataFetchService.testConnection(config);
        boolean success = statusCode >= 200 && statusCode < 300;
        return ResponseEntity.ok(Map.of("success", success, "statusCode", statusCode));
    }
}
