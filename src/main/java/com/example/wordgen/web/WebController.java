package com.example.wordgen.web;

import com.example.wordgen.entity.DocumentTemplate;
import com.example.wordgen.service.TemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class WebController {

    private final TemplateService templateService;

    @GetMapping("/")
    public String index() {
        return "redirect:/templates";
    }

    @GetMapping("/templates")
    public String templateList(Model model) {
        model.addAttribute("templates", templateService.listAll());
        return "template-list";
    }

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

    @GetMapping("/templates/{id}/edit")
    public String editTemplateForm(@PathVariable Long id, Model model) {
        model.addAttribute("template", templateService.getById(id));
        model.addAttribute("variables", templateService.getTemplateVariables(id));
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
}
