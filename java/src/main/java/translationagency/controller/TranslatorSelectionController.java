package translationagency.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.model.Order;
import translationagency.service.OrderService;
import translationagency.service.TranslatorSelectionService;
import translationagency.service.OrderOfferService;

import java.math.BigDecimal;

@Controller
public class TranslatorSelectionController {

    private final OrderService orderService;
    private final TranslatorSelectionService selectionService;
    private final OrderOfferService offerService;

    public TranslatorSelectionController(
            OrderService orderService,
            TranslatorSelectionService selectionService,
            OrderOfferService offerService
    ) {
        this.orderService = orderService;
        this.selectionService = selectionService;
        this.offerService = offerService;
    }

    @GetMapping("/manager/orders/{id}/selection")
    public String selection(
            @PathVariable long id,
            Authentication authentication,
            Model model
    ) {

        Order order = orderService.getOrder(
                id,
                authentication
        );

        model.addAttribute("order", order);

        try {

            model.addAttribute(
                    "candidates",
                    selectionService.findCandidates(
                            id,
                            authentication
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            model.addAttribute(
                    "formError",
                    e.getMessage()
            );
        }

        return "orders/selection";
    }

    @PostMapping("/manager/orders/{id}/selection")
    public String sendOffer(
            @PathVariable long id,
            @RequestParam long translatorId,
            @RequestParam BigDecimal reward,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            offerService.sendOffer(
                    id,
                    translatorId,
                    reward,
                    authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Предложение успешно отправлено переводчику"
            );

            return "redirect:/manager/orders/" + id;

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    e.getMessage()
            );

            return "redirect:/manager/orders/"
                    + id + "/selection";
        }
    }
}