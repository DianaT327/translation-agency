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

import java.time.LocalDate;

@Controller
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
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

        Order order = orderService.getOrder(
                id, authentication
        );

        model.addAttribute("order", order);

        model.addAttribute(
                "documents",
                orderService.getDocuments(id, authentication)
        );

        prepareCommonModel(model, authentication);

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
}
