package com.clienthub.web;

import com.clienthub.user.CurrentUser;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class HomeController {

    private final boolean seed;

    public HomeController(@Value("${app.seed}") boolean seed) {
        this.seed = seed;
    }

    /** After login, each role goes to its most useful page. */
    @GetMapping("/")
    public String home(@AuthenticationPrincipal CurrentUser me) {
        return switch (me.getRole()) {
            case CLIENT -> "redirect:/tickets";
            case ENGINEER -> "redirect:/tickets?assigneeId=" + me.getId();
            case MANAGER -> "redirect:/dashboard";
            case ADMIN -> "redirect:/admin/users";
        };
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal CurrentUser me, Model model) {
        // The demo logins are shown only when the demo data exists
        model.addAttribute("demo", seed);
        return me == null ? "login" : "redirect:/";
    }

    /** Errors that happen outside a controller: a refused request, or a page that failed while rendering. */
    @RequestMapping("/error")
    public String error(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = code instanceof Integer value ? value : response.getStatus();
        model.addAttribute("status", status < 400 ? 404 : status);
        response.setStatus(status < 400 ? 404 : status);
        return "error";
    }
}
