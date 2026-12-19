package translationagency.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import translationagency.dto.ClientEditDto;
import translationagency.service.ClientService;

@Controller
@RequestMapping("/manager/clients")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    public String clients(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String clientType,
            @RequestParam(required = false) Boolean active,
            Model model
    ) {

        model.addAttribute(
                "clients",
                clientService.getClients(search, clientType, active)
        );

        model.addAttribute(
                "totalClients",
                clientService.countClients()
        );

        model.addAttribute(
                "individualClients",
                clientService.countClientsByType("INDIVIDUAL")
        );

        model.addAttribute(
                "legalEntityClients",
                clientService.countClientsByType("LEGAL_ENTITY")
        );

        model.addAttribute("search", search);
        model.addAttribute("clientType", clientType);
        model.addAttribute("active", active);

        return "manager/clients/index";
    }

    @GetMapping("/{id}")
    public String clientDetails(
            @PathVariable long id,
            Model model
    ) {

        model.addAttribute(
                "client",
                clientService.getClient(id)
        );

        return "manager/clients/details";
    }

    @GetMapping("/{id}/edit")
    public String editForm(
            @PathVariable long id,
            Model model
    ) {

        model.addAttribute(
                "client",
                clientService.getClient(id)
        );

        model.addAttribute(
                "clientEditDto",
                clientService.getEditDto(id)
        );

        return "manager/clients/edit";
    }

    @PostMapping("/{id}/edit")
    public String updateClient(
            @PathVariable long id,
            @Valid
            @ModelAttribute("clientEditDto")
            ClientEditDto clientEditDto,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "client",
                    clientService.getClient(id)
            );

            return "manager/clients/edit";
        }

        try {

            clientService.updateClient(id, clientEditDto);

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "editError",
                    exception.getMessage()
            );

            model.addAttribute(
                    "client",
                    clientService.getClient(id)
            );

            return "manager/clients/edit";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Данные клиента успешно обновлены"
        );

        return "redirect:/manager/clients/" + id;
    }

    @PostMapping("/{id}/status")
    public String updateStatus(
            @PathVariable long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes
    ) {

        clientService.updateActiveStatus(id, active);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                active
                        ? "Учётная запись разблокирована"
                        : "Учётная запись заблокирована"
        );

        return "redirect:/manager/clients/" + id;
    }
}
