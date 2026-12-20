package translationagency.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import translationagency.dto.ChangePasswordDto;
import translationagency.dto.ClientProfileDto;
import translationagency.service.ClientProfileService;
import translationagency.service.PasswordService;

@Controller
@RequestMapping("/client/profile")
public class ClientProfileController {

    private final ClientProfileService clientProfileService;
    private final PasswordService passwordService;

    public ClientProfileController(
            ClientProfileService clientProfileService,
            PasswordService passwordService
    ) {
        this.clientProfileService = clientProfileService;
        this.passwordService = passwordService;
    }

    @GetMapping
    public String profile(
            Authentication authentication,
            Model model
    ) {

        model.addAttribute(
                "client",
                clientProfileService.getProfile(authentication)
        );

        model.addAttribute(
                "profileDto",
                clientProfileService.getProfileDto(authentication)
        );

        return "client/profile";
    }

    @PostMapping
    public String updateProfile(
            @Valid @ModelAttribute("profileDto")
            ClientProfileDto dto,

            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "client",
                    clientProfileService.getProfile(authentication)
            );

            return "client/profile";
        }

        try {

            clientProfileService.updateProfile(
                    dto,
                    authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Данные профиля успешно обновлены"
            );

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "profileError",
                    exception.getMessage()
            );

            model.addAttribute(
                    "client",
                    clientProfileService.getProfile(authentication)
            );

            return "client/profile";

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "profileError",
                    "Не удалось сохранить данные профиля"
            );
        }

        return "redirect:/client/profile";
    }

    @PostMapping("/password")
    public String changePassword(
            @Valid @ModelAttribute("passwordDto")
            ChangePasswordDto dto,

            BindingResult bindingResult,
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "Заполните все поля. Новый пароль должен "
                            + "содержать от 8 до 72 символов"
            );

            return "redirect:/client/profile";
        }

        try {

            passwordService.changePassword(
                    dto,
                    authentication
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    exception.getMessage()
            );

            return "redirect:/client/profile";

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "Не удалось изменить пароль"
            );

            return "redirect:/client/profile";
        }

        SecurityContextLogoutHandler logoutHandler =
                new SecurityContextLogoutHandler();

        logoutHandler.logout(
                request,
                response,
                authentication
        );

        return "redirect:/login?passwordChanged";
    }
}