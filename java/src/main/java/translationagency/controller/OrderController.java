package translationagency.controller;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import translationagency.dto.OrderCreateDto;
import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.service.OrderService;
import translationagency.dto.OrderTermsDto;
import translationagency.model.OrderRecommendation;
import translationagency.repository.OrderOfferRepository;
import translationagency.service.PaymentService;

import java.time.LocalDate;

@Controller
public class OrderController {

    private final OrderService orderService;
    private final OrderOfferRepository offerRepository;
    private final PaymentService paymentService;

    public OrderController(
            OrderService orderService,
            OrderOfferRepository offerRepository,
            PaymentService paymentService
    ) {
        this.orderService = orderService;
        this.offerRepository = offerRepository;
        this.paymentService = paymentService;
    }

    @GetMapping({"/manager/orders", "/client/orders"})
    public String orders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) OrderStatus status,
            Authentication authentication,
            Model model
    ) {

        model.addAttribute(
                "orders",
                orderService.getOrders(
                        search, status, authentication
                )
        );

        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("search", search);
        model.addAttribute("selectedStatus", status);

        prepareCommonModel(model, authentication);

        return "orders/index";
    }

    @GetMapping({
            "/manager/orders/new",
            "/client/orders/new"
    })
    public String createForm(
            Authentication authentication,
            Model model
    ) {

        OrderCreateDto dto = new OrderCreateDto();

        model.addAttribute("orderDto", dto);

        prepareFormModel(model, authentication);

        return "orders/create";
    }

    @PostMapping({
            "/manager/orders/new",
            "/client/orders/new"
    })
    public String createOrder(
            @Valid @ModelAttribute("orderDto")
            OrderCreateDto dto,
            BindingResult bindingResult,
            @RequestParam(value = "file", required = false)
            MultipartFile file,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            prepareFormModel(model, authentication);

            return "orders/create";
        }

        try {

            long orderId = orderService.createOrder(
                    dto, file, authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Заказ успешно создан"
            );

            return "redirect:"
                    + getOrdersPath(authentication)
                    + "/" + orderId;

        } catch (IllegalArgumentException e) {

            model.addAttribute(
                    "formError",
                    e.getMessage()
            );

        } catch (IllegalStateException e) {

            model.addAttribute(
                    "formError",
                    "Не удалось создать заказ. Попробуйте ещё раз."
            );
        }

        prepareFormModel(model, authentication);

        return "orders/create";
    }

    @GetMapping({
            "/manager/orders/{id}",
            "/client/orders/{id}"
    })

    public String details(
            @PathVariable long id,
            Authentication authentication,
            Model model
    ) {
        Order order = orderService.getOrder(id, authentication);

        model.addAttribute("order", order);

        model.addAttribute(
                "documents",
                orderService.getDocuments(id, authentication)
        );

        prepareCommonModel(model, authentication);

        if (isManager(authentication)
                && order.status() == OrderStatus.NEW) {

            OrderTermsDto dto = new OrderTermsDto();

            try {
                OrderRecommendation recommendation =
                        orderService.getRecommendation(
                                id, authentication
                        );

                model.addAttribute(
                        "recommendation", recommendation
                );

                dto.setTotalPrice(
                        recommendation.recommendedPrice()
                );

                dto.setAgreedDeadline(
                        recommendation.recommendedDeadline()
                );

            } catch (IllegalStateException | IllegalArgumentException e) {

                model.addAttribute(
                        "calculationError",
                        "Автоматический расчёт недоступен. "
                                + "Укажите условия вручную."
                );
            }

            if (!model.containsAttribute("termsDto")) {
                model.addAttribute("termsDto", dto);
            }

            model.addAttribute("today", LocalDate.now());
        }

        if (isManager(authentication)
                && order.status() == OrderStatus.AWAITING_TRANSLATOR) {

            model.addAttribute(
                    "pendingOffer",
                    offerRepository.findPendingOffer(id)
            );
        }

        if (order.status() == OrderStatus.READY_FOR_DOWNLOAD
                || order.status() == OrderStatus.COMPLETED) {

            model.addAttribute(
                    "payment",
                    paymentService.getPayment(id, authentication)
                            .orElse(null)
            );
        }

        return "orders/details";
    }

    private void prepareFormModel(
            Model model,
            Authentication authentication
    ) {

        model.addAttribute(
                "languages",
                orderService.getLanguages()
        );

        model.addAttribute(
                "specializations",
                orderService.getSpecializations()
        );

        if (isManager(authentication)) {

            model.addAttribute(
                    "clients",
                    orderService.getClients()
            );
        }

        model.addAttribute("today", LocalDate.now());

        prepareCommonModel(model, authentication);
    }

    private void prepareCommonModel(
            Model model,
            Authentication authentication
    ) {

        model.addAttribute(
                "manager",
                isManager(authentication)
        );

        model.addAttribute(
                "ordersPath",
                getOrdersPath(authentication)
        );
    }

    private String getOrdersPath(
            Authentication authentication
    ) {

        return isManager(authentication)
                ? "/manager/orders"
                : "/client/orders";
    }

    private boolean isManager(
            Authentication authentication
    ) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                );
    }

    @PostMapping("/manager/orders/{id}/terms")
    public String proposeTerms(
            @PathVariable long id,
            @Valid @ModelAttribute("termsDto")
            OrderTermsDto dto,
            BindingResult bindingResult,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        if (bindingResult.hasErrors()) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Проверьте стоимость и срок выполнения заказа"
            );

            redirectAttributes.addFlashAttribute(
                    "termsDto", dto
            );

            return "redirect:/manager/orders/" + id;
        }

        try {
            orderService.proposeTerms(
                    id, dto, authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Условия заказа отправлены клиенту"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "formError", e.getMessage()
            );

            redirectAttributes.addFlashAttribute(
                    "termsDto", dto
            );

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось сохранить условия заказа"
            );

            redirectAttributes.addFlashAttribute(
                    "termsDto", dto
            );
        }

        return "redirect:/manager/orders/" + id;
    }

    @PostMapping("/client/orders/{id}/terms/respond")
    public String respondToTerms(
            @PathVariable long id,
            @RequestParam boolean accepted,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {

        try {
            orderService.respondToTerms(
                    id, accepted, authentication
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    accepted
                            ? "Условия заказа согласованы"
                            : "Заказ отменён"
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "formError", e.getMessage()
            );

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "formError",
                    "Не удалось сохранить решение"
            );
        }

        return "redirect:/client/orders/" + id;
    }
}