package translationagency.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.dto.TranslatorCreateDto;
import translationagency.dto.TranslatorEditDto;
import translationagency.model.Translator;
import translationagency.service.TranslatorService;

import java.util.List;

@Controller
@RequestMapping("/manager/translators")
public class TranslatorController {

    private final TranslatorService translatorService;

    public TranslatorController(
            TranslatorService translatorService
    ) {
        this.translatorService = translatorService;
    }

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.setAutoGrowCollectionLimit(56);
    }

    @GetMapping
    public String index(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean available,
            @RequestParam(required = false) Long sourceLanguageId,
            @RequestParam(required = false) Long targetLanguageId,
            @RequestParam(required = false) Long specializationId,
            Model model
    ) {

        List<Translator> translators =
                translatorService.getTranslators(
                        search,
                        active,
                        available,
                        sourceLanguageId,
                        targetLanguageId,
                        specializationId
                );

        List<Translator> allTranslators =
                translatorService.getTranslators(
                        null, null, null,
                        null, null, null
                );

        long availableCount = allTranslators.stream()
                .filter(Translator::isAssignable)
                .count();

        long blockedCount = allTranslators.stream()
                .filter(translator -> !translator.isActive())
                .count();

        model.addAttribute("translators", translators);
        model.addAttribute("totalTranslators", allTranslators.size());
        model.addAttribute("availableTranslators", availableCount);
        model.addAttribute("blockedTranslators", blockedCount);

        model.addAttribute("search", search);
        model.addAttribute("active", active);
        model.addAttribute("available", available);
        model.addAttribute("sourceLanguageId", sourceLanguageId);
        model.addAttribute("targetLanguageId", targetLanguageId);
        model.addAttribute("specializationId", specializationId);

        addReferenceData(model);

        return "manager/translators/index";
    }

    @GetMapping("/new")
    public String createForm(Model model) {

        model.addAttribute(
                "translatorDto",
                translatorService.getCreateDto()
        );

        addReferenceData(model);

        return "manager/translators/create";
    }

    @PostMapping("/new")
    public String create(
            @Valid @ModelAttribute("translatorDto")
            TranslatorCreateDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {
            addReferenceData(model);
            return "manager/translators/create";
        }

        try {

            long id = translatorService.createTranslator(dto);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Переводчик успешно добавлен"
            );

            return "redirect:/manager/translators/" + id;

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "formError",
                    exception.getMessage()
            );

            addReferenceData(model);

            return "manager/translators/create";
        }
    }

    @GetMapping("/{id}")
    public String details(
            @PathVariable long id,
            Model model
    ) {

        model.addAttribute(
                "translator",
                translatorService.getTranslator(id)
        );

        return "manager/translators/details";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable long id,
            Model model
    ) {

        model.addAttribute(
                "translator",
                translatorService.getTranslator(id)
        );

        model.addAttribute(
                "translatorDto",
                translatorService.getEditDto(id)
        );

        addReferenceData(model);

        return "manager/translators/edit";
    }

    @PostMapping("/{id}/edit")
    public String edit(
            @PathVariable long id,
            @Valid @ModelAttribute("translatorDto")
            TranslatorEditDto dto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            addEditFormData(id, model);

            return "manager/translators/edit";
        }

        try {

            translatorService.updateTranslator(id, dto);

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "formError",
                    exception.getMessage()
            );

            addEditFormData(id, model);

            return "manager/translators/edit";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Данные переводчика успешно обновлены"
        );

        return "redirect:/manager/translators/" + id;
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes
    ) {

        translatorService.updateActiveStatus(id, active);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                active
                        ? "Учётная запись разблокирована"
                        : "Учётная запись заблокирована"
        );

        return "redirect:/manager/translators/" + id;
    }

    @PostMapping("/{id}/availability")
    public String updateAvailability(
            @PathVariable long id,
            @RequestParam boolean available,
            RedirectAttributes redirectAttributes
    ) {

        translatorService.updateAvailability(id, available);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                available
                        ? "Переводчик доступен для новых заказов"
                        : "Переводчик недоступен для новых заказов"
        );

        return "redirect:/manager/translators/" + id;
    }

    private void addReferenceData(Model model) {

        model.addAttribute(
                "languages",
                translatorService.getLanguages()
        );

        model.addAttribute(
                "specializations",
                translatorService.getSpecializations()
        );
    }

    private void addEditFormData(long id, Model model) {

        model.addAttribute(
                "translator",
                translatorService.getTranslator(id)
        );

        addReferenceData(model);
    }
}
