package com.example.wordgen.repository;

import com.example.wordgen.entity.TemplateFieldMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TemplateFieldMappingRepository extends JpaRepository<TemplateFieldMapping, Long> {

    List<TemplateFieldMapping> findByTemplateId(Long templateId);

    void deleteByTemplateId(Long templateId);
}
