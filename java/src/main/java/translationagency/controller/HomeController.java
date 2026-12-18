package translationagency.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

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
    public String managerHome() {
        return "index";
    }

    @GetMapping("/client")
    public String clientHome() {
        return "client/index";
    }

    @GetMapping("/translator")
    public String translatorHome() {
        return "translator/index";
    }
}
