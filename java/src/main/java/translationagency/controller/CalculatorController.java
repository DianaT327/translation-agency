package translationagency.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import translationagency.dto.CalculatorDto;
import translationagency.service.CalculatorService;
import translationagency.service.TariffService;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class CalculatorController {

    private final CalculatorService calculatorService;
    private final TariffService tariffService;

    public CalculatorController(
            CalculatorService calculatorService,
            TariffService tariffService
    ) {
        this.calculatorService = calculatorService;
        this.tariffService = tariffService;
    }

    @GetMapping({
            "/manager/calculator",
            "/client/calculator"
    })
    public String showCalculator(
            Model model,
            Authentication authentication
    ) {

        model.addAttribute(
                "calculatorDto",
                new CalculatorDto()
        );

        prepareModel(model, authentication);

        return "calculator/index";
    }

    @PostMapping({
            "/manager/calculator",
            "/client/calculator"
    })
    public String calculate(
            @Valid @ModelAttribute("calculatorDto")
            CalculatorDto dto,
            BindingResult bindingResult,
            @RequestParam(value = "file", required = false)
            MultipartFile file,
            Model model,
            Authentication authentication
    ) {

        prepareModel(model, authentication);

        if (bindingResult.hasErrors()) {
            return "calculator/index";
        }

        try {

            model.addAttribute(
                    "result",
                    calculatorService.calculate(dto, file)
            );

        } catch (IllegalArgumentException e) {

            model.addAttribute(
                    "formError",
                    e.getMessage()
            );

        } catch (IllegalStateException e) {

            model.addAttribute(
                    "formError",
                    "Не удалось выполнить расчёт. Попробуйте позже."
            );
        }

        return "calculator/index";
    }

    private void prepareModel(
            Model model,
            Authentication authentication
    ) {

        boolean manager = authentication
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                );

        model.addAttribute(
                "languages",
                tariffService.getLanguages()
        );

        model.addAttribute(
                "specializations",
                tariffService.getSpecializations()
        );

        model.addAttribute("manager", manager);

        model.addAttribute(
                "calculatorPath",
                manager
                        ? "/manager/calculator"
                        : "/client/calculator"
        );
    }
}
