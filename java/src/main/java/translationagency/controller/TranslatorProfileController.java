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
import translationagency.dto.TranslatorProfileDto;
import translationagency.service.PasswordService;
import translationagency.service.TranslatorProfileService;

@Controller
@RequestMapping("/translator/profile")
public class TranslatorProfileController {

    private final TranslatorProfileService profileService;
    private final PasswordService passwordService;

    public TranslatorProfileController(
            TranslatorProfileService profileService,
            PasswordService passwordService
    ) {
        this.profileService = profileService;
        this.passwordService = passwordService;
    }

    @GetMapping
    public String profile(
            Authentication authentication,
            Model model
    ) {

        model.addAttribute(
                "translator",
                profileService.getProfile(authentication)
        );

        model.addAttribute(
                "profileDto",
                profileService.getProfileDto(authentication)
        );

        return "translator/profile";
    }

    @PostMapping
    public String updateProfile(
            @Valid @ModelAttribute("profileDto")
            TranslatorProfileDto dto,
            BindingResult bindingResult,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "translator",
                    profileService.getProfile(authentication)
            );

            return "translator/profile";
        }

        try {

            profileService.updateProfile(dto, authentication);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Личные данные успешно обновлены"
            );

            return "redirect:/translator/profile";

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "translator",
                    profileService.getProfile(authentication)
            );

            model.addAttribute(
                    "profileError",
                    exception.getMessage()
            );

            return "translator/profile";

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "profileError",
                    "Не удалось сохранить личные данные"
            );

            return "redirect:/translator/profile";
        }
    }

    @PostMapping("/availability")
    public String updateAvailability(
            @RequestParam("available") boolean available,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            profileService.updateAvailability(
                    available,
                    authentication
            );

            redirectAttributes.addFlashAttribute(
                    "availabilitySuccess",
                    available
                            ? "Вы доступны для новых заказов"
                            : "Вы недоступны для новых заказов"
            );

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "availabilityError",
                    "Не удалось изменить доступность"
            );
        }

        return "redirect:/translator/profile";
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
                    bindingResult.getAllErrors()
                            .getFirst()
                            .getDefaultMessage()
            );

            return "redirect:/translator/profile";
        }

        try {

            passwordService.changePassword(
                    dto,
                    authentication
            );

            new SecurityContextLogoutHandler().logout(
                    request,
                    response,
                    authentication
            );

            return "redirect:/login?passwordChanged";

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    exception.getMessage()
            );

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    "Не удалось изменить пароль"
            );
        }

        return "redirect:/translator/profile";
    }
}