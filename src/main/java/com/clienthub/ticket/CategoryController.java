package com.clienthub.ticket;

import com.clienthub.assignment.SkillService;
import com.clienthub.common.RuleException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
public class CategoryController {

    private static final int MAX_NAME = 80;

    private final CategoryService categories;
    private final SkillService skills;

    public CategoryController(CategoryService categories, SkillService skills) {
        this.categories = categories;
        this.skills = skills;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", categories.list(page));
        model.addAttribute("skills", skills.options());
        return "admin/categories";
    }

    @PostMapping
    public String save(@RequestParam(required = false) Long id, @RequestParam String name,
                       @RequestParam(required = false) Long skillId, RedirectAttributes redirect) {
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME) {
            redirect.addFlashAttribute("flashError", "Enter a category name of 1 to " + MAX_NAME + " characters");
            return "redirect:/admin/categories";
        }
        try {
            categories.save(id, trimmed, skillId);
            redirect.addFlashAttribute("flash", "Saved " + trimmed);
        } catch (RuleException e) {
            redirect.addFlashAttribute("flashError", e.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            categories.delete(id);
            redirect.addFlashAttribute("flash", "Category deleted");
        } catch (RuleException e) {
            redirect.addFlashAttribute("flashError", e.getMessage());
        }
        return "redirect:/admin/categories";
    }
}
