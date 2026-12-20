package translationagency.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.service.OrderReviewService;

@Controller
@RequestMapping("/manager/orders")
public class OrderReviewController {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderReviewController.class);

    private final OrderReviewService orderReviewService;

    public OrderReviewController(
            OrderReviewService orderReviewService
    ) {
        this.orderReviewService = orderReviewService;
    }

    @PostMapping("/{id}/review")
    public String reviewTranslation(
            @PathVariable long id,
            @RequestParam boolean approved,
            @RequestParam(required = false) String comment,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            orderReviewService.reviewTranslation(
                    id,
                    approved,
                    comment,
                    authentication
            );

            String message = approved
                    ? "Перевод одобрен. Заказ ожидает оплаты"
                    : "Перевод возвращён на доработку";

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    message
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    exception.getMessage()
            );

        } catch (IllegalStateException exception) {

            logger.error(
                    "Ошибка проверки перевода заказа " + id,
                    exception
            );

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось сохранить результат проверки"
            );
        }

        return "redirect:/manager/orders/" + id;
    }
}