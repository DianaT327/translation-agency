package translationagency.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.service.PaymentService;

@Controller
@RequestMapping("/client/orders")
public class PaymentController {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{id}/pay")
    public String payOrder(
            @PathVariable long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            paymentService.payOrder(id, authentication);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Оплата выполнена. Перевод доступен для скачивания"
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    exception.getMessage()
            );

        } catch (IllegalStateException exception) {

            logger.error(
                    "Ошибка оплаты заказа " + id,
                    exception
            );

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось выполнить оплату заказа"
            );
        }

        return "redirect:/client/orders/" + id;
    }

    @PostMapping("/{id}/complete")
    public String completeOrder(
            @PathVariable long id,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {

            paymentService.completeOrder(id, authentication);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Заказ успешно завершён. Спасибо за обращение!"
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    exception.getMessage()
            );

        } catch (IllegalStateException exception) {

            logger.error(
                    "Ошибка завершения заказа " + id,
                    exception
            );

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось завершить заказ"
            );
        }

        return "redirect:/client/orders/" + id;
    }
}