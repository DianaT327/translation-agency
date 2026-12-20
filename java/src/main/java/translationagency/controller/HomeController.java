package translationagency.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;

import translationagency.service.DashboardService;

@Controller
public class HomeController {
    private final DashboardService dashboardService;

    public HomeController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String index(Authentication authentication) {

        if (authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_MANAGER"))) {
            return "redirect:/manager";
        }

        if (authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CLIENT"))) {
            return "redirect:/client";
        }

        if (authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_TRANSLATOR"))) {
            return "redirect:/translator";
        }

        return "redirect:/login";
    }

    @GetMapping("/manager")
    public String managerHome(
            Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "dashboard",
                dashboardService.getManagerDashboard(authentication)
        );

        model.addAttribute(
                "recentOrders",
                dashboardService.getRecentOrders(authentication)
        );

        return "index";
    }

    @GetMapping("/client")
    public String clientHome(
            Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "dashboard",
                dashboardService.getClientDashboard(authentication)
        );

        model.addAttribute(
                "recentOrders",
                dashboardService.getRecentOrders(authentication)
        );

        return "client/index";
    }

    @GetMapping("/translator")
    public String translatorHome(
            Authentication authentication,
            Model model
    ) {
        model.addAttribute(
                "dashboard",
                dashboardService.getTranslatorDashboard(authentication)
        );

        model.addAttribute(
                "upcomingOrders",
                dashboardService.getUpcomingOrders(authentication)
        );

        return "translator/index";
    }
}
