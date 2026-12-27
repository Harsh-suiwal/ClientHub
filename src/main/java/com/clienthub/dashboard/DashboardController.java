package com.clienthub.dashboard;

import java.time.Clock;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@PreAuthorize("hasRole('MANAGER')")
public class DashboardController {

    private final DashboardService dashboard;
    private final Clock clock;

    public DashboardController(DashboardService dashboard, Clock clock) {
        this.dashboard = dashboard;
        this.clock = clock;
    }

    @GetMapping("/dashboard")
    public String show(Model model) {
        model.addAttribute("d", dashboard.view());
        model.addAttribute("now", clock.instant());
        return "dashboard";
    }
}
