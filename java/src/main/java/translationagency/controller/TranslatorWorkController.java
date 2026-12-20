package translationagency.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.service.TranslatorWorkService;


@Controller
@RequestMapping("/translator")
public class TranslatorWorkController {

    private final TranslatorWorkService translatorWorkService;

    public TranslatorWorkController(
            TranslatorWorkService translatorWorkService
    ) {
        this.translatorWorkService = translatorWorkService;
    }

    @GetMapping("/orders")
    public String orders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) OrderStatus status,
            Authentication authentication,
            Model model
    ) {

        model.addAttribute(
                "orders",
                translatorWorkService.getOrders(
                        search, status, authentication
                )
        );

        model.addAttribute("statuses", new OrderStatus[]{
                OrderStatus.IN_PROGRESS,
                OrderStatus.UNDER_REVIEW,
                OrderStatus.REVISION_REQUIRED,
                OrderStatus.AWAITING_PAYMENT,
                OrderStatus.READY_FOR_DOWNLOAD
        });

        model.addAttribute("search", search);
        model.addAttribute("selectedStatus", status);

        model.addAttribute("history", false);
        model.addAttribute("activePage", "orders");
        model.addAttribute("pageTitle", "Мои заказы");

        return "translator/orders";
    }

    @GetMapping("/orders/{id}")
    public String details(
            @PathVariable long id,
            Authentication authentication,
            Model model
    ) {

        Order order = translatorWorkService.getOrder(
                id, authentication
        );

        model.addAttribute("order", order);

        model.addAttribute(
                "documents",
                translatorWorkService.getDocuments(
                        id, authentication
                )
        );

        model.addAttribute(
                "activePage",
                order.isFinal() ? "history" : "orders"
        );

        return "translator/order-details";
    }

    @GetMapping("/history")
    public String history(
            Authentication authentication,
            Model model
    ) {

        model.addAttribute(
                "orders",
                translatorWorkService.getHistory(authentication)
        );

        model.addAttribute("history", true);
        model.addAttribute("activePage", "history");
        model.addAttribute("pageTitle", "История заказов");

        return "translator/orders";
    }
    @PostMapping("/orders/{id}/submit")
    public String submitTranslation(
            @PathVariable long id,
            @RequestParam("file") MultipartFile file,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            translatorWorkService.submitTranslation(
                    id,
                    file,
                    authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Перевод успешно отправлен на проверку"
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    exception.getMessage()
            );

        } catch (IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось загрузить перевод. Попробуйте ещё раз"
            );

            org.slf4j.LoggerFactory
                    .getLogger(TranslatorWorkController.class)
                    .error("Ошибка загрузки перевода заказа " + id, exception);
        }

        return "redirect:/translator/orders/" + id;
    }
}