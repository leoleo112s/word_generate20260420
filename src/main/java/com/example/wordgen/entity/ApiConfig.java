package com.example.wordgen.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "api_config")
public class ApiConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "base_url", nullable = false, length = 500)
    private String baseUrl;

    @Column(length = 10)
    private String method = "GET";

    @Column(columnDefinition = "TEXT")
    private String headers;

    @Column(name = "auth_type", length = 20)
    private String authType = "NONE";

    @Column(name = "auth_value", columnDefinition = "TEXT")
    private String authValue;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
