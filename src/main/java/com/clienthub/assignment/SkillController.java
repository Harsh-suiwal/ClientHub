package com.clienthub.assignment;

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
@RequestMapping("/admin/skills")
@PreAuthorize("hasRole('ADMIN')")
public class SkillController {

    private static final int MAX_NAME = 80;

    private final SkillService skills;

    public SkillController(SkillService skills) {
        this.skills = skills;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "1") int page, Model model) {
        model.addAttribute("page", skills.list(page));
        return "admin/skills";
    }

    @PostMapping
    public String save(@RequestParam(required = false) Long id, @RequestParam String name,
                       RedirectAttributes redirect) {
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME) {
            redirect.addFlashAttribute("flashError", "Enter a skill name of 1 to " + MAX_NAME + " characters");
            return "redirect:/admin/skills";
        }
        try {
            skills.save(id, trimmed);
            redirect.addFlashAttribute("flash", "Saved " + trimmed);
        } catch (RuleException e) {
            redirect.addFlashAttribute("flashError", e.getMessage());
        }
        return "redirect:/admin/skills";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            skills.delete(id);
            redirect.addFlashAttribute("flash", "Skill deleted");
        } catch (RuleException e) {
            redirect.addFlashAttribute("flashError", e.getMessage());
        }
        return "redirect:/admin/skills";
    }
}
