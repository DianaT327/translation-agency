package translationagency.controller;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import translationagency.dto.AnalyticsPeriodDto;
import translationagency.model.AnalyticsPeriod;
import translationagency.model.AnalyticsResult;
import translationagency.service.AnalyticsService;

@Controller
@RequestMapping("/manager/analytics")
public class AnalyticsController {

    private static final Logger logger =
            LoggerFactory.getLogger(AnalyticsController.class);

    private final AnalyticsService analyticsService;

    public AnalyticsController(
            AnalyticsService analyticsService
    ) {
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public String analytics(
            @Valid @ModelAttribute("periodDto")
            AnalyticsPeriodDto dto,
            BindingResult bindingResult,
            Authentication authentication,
            Model model
    ) {

        if (bindingResult.hasErrors()) {

            model.addAttribute(
                    "analyticsError",
                    "Проверьте параметры отчётного периода"
            );

            return "analytics/index";
        }

        try {

            AnalyticsPeriod period =
                    analyticsService.resolvePeriod(dto);

            AnalyticsResult result =
                    analyticsService.calculateAnalytics(
                            period,
                            authentication
                    );

            model.addAttribute("period", period);
            model.addAttribute("analytics", result);

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "analyticsError",
                    exception.getMessage()
            );

        } catch (RuntimeException exception) {

            if (exception instanceof
                    org.springframework.security.access.AccessDeniedException) {
                throw exception;
            }

            logger.error(
                    "Ошибка формирования аналитики",
                    exception
            );

            model.addAttribute(
                    "analyticsError",
                    "Не удалось сформировать аналитику. Попробуйте позже."
            );
        }

        return "analytics/index";
    }
}