package com.example.wordgen.service;

import com.deepoove.poi.XWPFTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class DocumentRenderService {

    @Value("${app.output-dir}")
    private String outputDir;

    /**
     * 使用 poi-tl 渲染模板，输出到文件，返回输出文件路径
     */
    public String render(String templateFilePath, Map<String, Object> renderData, String fileNamePrefix) throws Exception {
        File outDir = Paths.get(outputDir).toAbsolutePath().toFile();
        if (!outDir.exists()) outDir.mkdirs();

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String shortId = UUID.randomUUID().toString().substring(0, 8);
        // 只保留 ASCII 字母数字和 -_，确保跨平台文件名兼容
        String safePrefix = (fileNamePrefix != null ? fileNamePrefix : "document")
                .replaceAll("[^a-zA-Z0-9\\-_]", "_")
                .replaceAll("_{2,}", "_")
                .replaceAll("^_+|_+$", "");
        if (safePrefix.isEmpty()) safePrefix = "document";
        String outputFileName = safePrefix + "_" + timestamp + "_" + shortId + ".docx";
        String outputPath = new File(outDir, outputFileName).getAbsolutePath();

        log.info("渲染文档: 模板={}, 输出={}", templateFilePath, outputPath);

        XWPFTemplate.compile(templateFilePath)
                .render(renderData)
                .writeToFile(outputPath);

        log.info("文档渲染完成: {}", outputPath);
        return outputPath;
    }

    /**
     * 从模板文件解析所有变量名（{{varName}} 格式），使用正则从文档文本提取
     */
    public java.util.List<String> parseTemplateVariables(String templateFilePath) {
        java.util.LinkedHashSet<String> variables = new java.util.LinkedHashSet<>();
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\{\\{([^{}]+?)\\}\\}");
        try (org.apache.poi.xwpf.usermodel.XWPFDocument doc =
                     new org.apache.poi.xwpf.usermodel.XWPFDocument(
                             new java.io.FileInputStream(templateFilePath))) {
            // 段落文本
            doc.getParagraphs().forEach(p -> {
                java.util.regex.Matcher m = pattern.matcher(p.getText());
                while (m.find()) {
                    String tag = m.group(1).trim();
                    // 去掉前缀符号 @, #, ?, !
                    if (!tag.isEmpty()) variables.add(tag.replaceAll("^[@#?!]", ""));
                }
            });
            // 表格文本
            doc.getTables().forEach(table ->
                    table.getRows().forEach(row ->
                            row.getTableCells().forEach(cell ->
                                    cell.getParagraphs().forEach(p -> {
                                        java.util.regex.Matcher m = pattern.matcher(p.getText());
                                        while (m.find()) {
                                            String tag = m.group(1).trim();
                                            if (!tag.isEmpty()) variables.add(tag.replaceAll("^[@#?!]", ""));
                                        }
                                    }))));
        } catch (Exception e) {
            log.warn("解析模板变量失败: {}", e.getMessage());
        }
        return new java.util.ArrayList<>(variables);
    }
}
