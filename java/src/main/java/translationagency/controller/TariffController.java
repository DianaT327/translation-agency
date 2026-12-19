package translationagency.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.dto.TariffCreateDto;
import translationagency.dto.TariffEditDto;
import translationagency.model.Tariff;
import translationagency.service.TariffService;

import java.util.List;

@Controller
@RequestMapping("/manager/tariffs")
public class TariffController {

    private final TariffService tariffService;

    public TariffController(TariffService tariffService) {
        this.tariffService = tariffService;
    }

    @GetMapping
    public String index(
            @RequestParam(required = false) Long sourceLanguageId,
            @RequestParam(required = false) Long targetLanguageId,
            @RequestParam(required = false) Long specializationId,
            @RequestParam(required = false) Boolean active,
            Model model
    ) {

        List<Tariff> tariffs = tariffService.getTariffs(
                sourceLanguageId,
                targetLanguageId,
                specializationId,
                active
        );

        List<Tariff> allTariffs = tariffService.getTariffs(
                null, null, null, null
        );

        long activeTariffs = allTariffs.stream()
                .filter(Tariff::active)
                .count();

        long inactiveTariffs = allTariffs.size() - activeTariffs;

        model.addAttribute("tariffs", tariffs);
        model.addAttribute("totalTariffs", allTariffs.size());
        model.addAttribute("activeTariffs", activeTariffs);
        model.addAttribute("inactiveTariffs", inactiveTariffs);

        model.addAttribute("sourceLanguageId", sourceLanguageId);
        model.addAttribute("targetLanguageId", targetLanguageId);
        model.addAttribute("specializationId", specializationId);
        model.addAttribute("active", active);

        addReferenceData(model);

        return "manager/tariffs/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute("tariffDto", tariffService.getCreateDto());

        addReferenceData(model);

        return "manager/tariffs/create";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("tariffDto") TariffCreateDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {
            addReferenceData(model);
            return "manager/tariffs/create";
        }

        try {

            tariffService.createTariff(dto);

        } catch (IllegalArgumentException e) {

            model.addAttribute("formError", e.getMessage());
            addReferenceData(model);

            return "manager/tariffs/create";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Тариф успешно создан"
        );

        return "redirect:/manager/tariffs";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable long id,
            Model model
    ) {

        model.addAttribute("tariff", tariffService.getTariff(id));
        model.addAttribute("tariffDto", tariffService.getEditDto(id));

        return "manager/tariffs/edit";
    }

    @PostMapping("/{id}/edit")
    public String update(
            @PathVariable long id,
            @Valid @ModelAttribute("tariffDto") TariffEditDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            model.addAttribute("tariff", tariffService.getTariff(id));

            return "manager/tariffs/edit";
        }

        tariffService.updateTariff(id, dto);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Тариф успешно обновлён"
        );

        return "redirect:/manager/tariffs";
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes
    ) {

        try {

            tariffService.updateActiveStatus(id, active);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    active
                            ? "Тариф успешно активирован"
                            : "Тариф успешно деактивирован"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/manager/tariffs";
    }

    private void addReferenceData(Model model) {

        model.addAttribute("languages", tariffService.getLanguages());
        model.addAttribute(
                "specializations",
                tariffService.getSpecializations()
        );
    }
}
