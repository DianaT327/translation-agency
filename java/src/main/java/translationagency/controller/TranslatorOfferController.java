package translationagency.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.model.OrderOffer;
import translationagency.service.TranslatorOfferService;

import java.util.List;

@Controller
public class TranslatorOfferController {

    private final TranslatorOfferService offerService;

    public TranslatorOfferController(
            TranslatorOfferService offerService
    ) {
        this.offerService = offerService;
    }

    @GetMapping("/translator/offers")
    public String offers(
            Authentication authentication,
            Model model
    ) {

        List<OrderOffer> offers =
                offerService.getOffers(authentication);

        model.addAttribute("offers", offers);

        model.addAttribute(
                "pendingCount",
                offers.stream()
                        .filter(OrderOffer::isPending)
                        .count()
        );

        return "translator/offers";
    }

    @PostMapping("/translator/offers/{id}/respond")
    public String respond(
            @PathVariable long id,
            @RequestParam boolean accepted,
            @RequestParam(required = false) String comment,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            offerService.respondToOffer(
                    id,
                    accepted,
                    comment,
                    authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    accepted
                            ? "Предложение принято. Заказ назначен вам."
                            : "Предложение отклонено."
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    e.getMessage()
            );
        }

        return "redirect:/translator/offers";
    }
}