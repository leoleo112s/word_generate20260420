package com.example.wordgen.web;

import com.example.wordgen.entity.ApiConfig;
import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.repository.ApiConfigRepository;
import com.example.wordgen.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class WebController {

    private final TemplateService templateService;
    private final ApiConfigRepository apiConfigRepository;

    @GetMapping("/")
    public String index() {
        return "redirect:/templates";
    }

    // ---- 模板列表 ----

    @GetMapping("/templates")
    public String templateList(Model model) {
        model.addAttribute("templates", templateService.listAll());
        return "template-list";
    }

    // ---- 新建模板 ----

    @GetMapping("/templates/new")
    public String newTemplateForm(Model model) {
        model.addAttribute("template", new DocumentTemplate());
        model.addAttribute("isNew", true);
        return "template-edit";
    }

    @PostMapping("/templates/new")
    public String createTemplate(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String intentKeywords,
            @RequestParam(required = false) MultipartFile file,
            RedirectAttributes ra) {
        try {
            DocumentTemplate t = templateService.create(name, description, intentKeywords, file);
            ra.addFlashAttribute("success", "模板创建成功");
            return "redirect:/templates/" + t.getId() + "/edit";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "创建失败: " + e.getMessage());
            return "redirect:/templates/new";
        }
    }

    // ---- 编辑模板 ----

    @GetMapping("/templates/{id}/edit")
    public String editTemplateForm(@PathVariable Long id, Model model) {
        DocumentTemplate template = templateService.getById(id);
        List<ApiConfig> apiConfigs = apiConfigRepository.findAll();
        List<String> variables = templateService.getTemplateVariables(id);

        model.addAttribute("template", template);
        model.addAttribute("apiConfigs", apiConfigs);
        model.addAttribute("variables", variables);
        model.addAttribute("mappings", templateService.getMappings(id));
        model.addAttribute("isNew", false);
        return "template-edit";
    }

    @PostMapping("/templates/{id}/edit")
    public String updateTemplate(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String intentKeywords,
            @RequestParam(required = false) MultipartFile file,
            RedirectAttributes ra) {
        try {
            templateService.update(id, name, description, intentKeywords, file);
            ra.addFlashAttribute("success", "模板已更新");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "更新失败: " + e.getMessage());
        }
        return "redirect:/templates/" + id + "/edit";
    }

    @PostMapping("/templates/{id}/delete")
    public String deleteTemplate(@PathVariable Long id, RedirectAttributes ra) {
        templateService.delete(id);
        ra.addFlashAttribute("success", "模板已删除");
        return "redirect:/templates";
    }

    // ---- API 连接配置 ----

    @GetMapping("/api-configs")
    public String apiConfigList(Model model) {
        model.addAttribute("configs", apiConfigRepository.findAll());
        return "api-config-list";
    }

    @PostMapping("/api-configs/save")
    public String saveApiConfig(
            @RequestParam(required = false) Long id,
            @RequestParam String name,
            @RequestParam String baseUrl,
            @RequestParam(defaultValue = "GET") String method,
            @RequestParam(required = false) String headers,
            @RequestParam(defaultValue = "NONE") String authType,
            @RequestParam(required = false) String authValue,
            RedirectAttributes ra) {
        ApiConfig config = id != null ? apiConfigRepository.findById(id).orElse(new ApiConfig()) : new ApiConfig();
        config.setName(name);
        config.setBaseUrl(baseUrl);
        config.setMethod(method);
        config.setHeaders(headers);
        config.setAuthType(authType);
        config.setAuthValue(authValue);
        apiConfigRepository.save(config);
        ra.addFlashAttribute("success", "API 配置已保存");
        return "redirect:/api-configs";
    }

    @PostMapping("/api-configs/{id}/delete")
    public String deleteApiConfig(@PathVariable Long id, RedirectAttributes ra) {
        apiConfigRepository.deleteById(id);
        ra.addFlashAttribute("success", "API 配置已删除");
        return "redirect:/api-configs";
    }
}
