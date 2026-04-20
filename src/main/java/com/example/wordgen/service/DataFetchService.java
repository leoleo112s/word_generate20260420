package com.example.wordgen.service;

import com.example.wordgen.entity.ApiConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class DataFetchService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 调用业务系统 API，返回响应 JSON 字符串
     *
     * @param apiConfig   API 连接配置
     * @param queryParams 追加到请求的查询参数（占位符已替换完毕）
     * @return 响应体 JSON 字符串
     */
    public String fetchData(ApiConfig apiConfig, Map<String, String> queryParams) {
        HttpHeaders headers = buildHeaders(apiConfig);
        String url = buildUrl(apiConfig.getBaseUrl(), queryParams);
        HttpMethod method = HttpMethod.valueOf(apiConfig.getMethod().toUpperCase());

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        log.debug("调用业务 API: {} {}", method, url);

        ResponseEntity<String> response = restTemplate.exchange(url, method, entity, String.class);
        return response.getBody();
    }

    /**
     * 测试 API 连通性，返回响应状态码
     */
    public int testConnection(ApiConfig apiConfig) {
        try {
            HttpHeaders headers = buildHeaders(apiConfig);
            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    apiConfig.getBaseUrl(), HttpMethod.GET, entity, String.class);
            return response.getStatusCode().value();
        } catch (Exception e) {
            log.warn("API 连通性测试失败: {}", e.getMessage());
            return -1;
        }
    }

    private HttpHeaders buildHeaders(ApiConfig apiConfig) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 解析自定义 headers
        if (apiConfig.getHeaders() != null && !apiConfig.getHeaders().isBlank()) {
            try {
                Map<?, ?> customHeaders = objectMapper.readValue(apiConfig.getHeaders(), Map.class);
                customHeaders.forEach((k, v) -> headers.set(k.toString(), v.toString()));
            } catch (Exception e) {
                log.warn("解析 API headers 失败: {}", e.getMessage());
            }
        }

        // 认证
        if ("BEARER".equalsIgnoreCase(apiConfig.getAuthType()) && apiConfig.getAuthValue() != null) {
            headers.set("Authorization", "Bearer " + apiConfig.getAuthValue());
        } else if ("BASIC".equalsIgnoreCase(apiConfig.getAuthType()) && apiConfig.getAuthValue() != null) {
            headers.set("Authorization", "Basic " + apiConfig.getAuthValue());
        }

        return headers;
    }

    private String buildUrl(String baseUrl, Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return baseUrl;
        }
        StringBuilder sb = new StringBuilder(baseUrl);
        if (!baseUrl.contains("?")) {
            sb.append("?");
        } else {
            sb.append("&");
        }
        queryParams.forEach((k, v) -> sb.append(k).append("=").append(v).append("&"));
        String url = sb.toString();
        return url.endsWith("&") ? url.substring(0, url.length() - 1) : url;
    }
}
