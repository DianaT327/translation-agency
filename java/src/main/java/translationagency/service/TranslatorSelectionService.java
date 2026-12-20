package translationagency.service;

import com.google.gson.Gson;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.Order;
import translationagency.model.OrderStatus;
import translationagency.model.Translator;
import translationagency.model.TranslatorCandidate;
import translationagency.model.Specialization;
import translationagency.repository.TranslatorRepository;
import translationagency.repository.TranslatorSelectionRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class TranslatorSelectionService {

    private final OrderService orderService;
    private final TranslatorRepository translatorRepository;
    private final TranslatorSelectionRepository selectionRepository;
    private final PythonService pythonService;

    private final Gson gson = new Gson();

    public TranslatorSelectionService(
            OrderService orderService,
            TranslatorRepository translatorRepository,
            TranslatorSelectionRepository selectionRepository,
            PythonService pythonService
    ) {
        this.orderService = orderService;
        this.translatorRepository = translatorRepository;
        this.selectionRepository = selectionRepository;
        this.pythonService = pythonService;
    }

    public List<TranslatorCandidate> findCandidates(
            long orderId,
            Authentication authentication
    ) {

        boolean manager = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_MANAGER")
                );

        if (!manager) {
            throw new AccessDeniedException(
                    "Подбор переводчиков доступен только менеджеру"
            );
        }

        Order order = orderService.getOrder(
                orderId,
                authentication
        );

        if (order.status() != OrderStatus.APPROVED) {
            throw new IllegalArgumentException(
                    "Условия заказа должны быть согласованы"
            );
        }

        List<Translator> translators =
                translatorRepository.findAll(
                        null,
                        true,
                        true,
                        order.sourceLanguageId(),
                        order.targetLanguageId(),
                        order.specializationId()
                );

        Set<Long> rejectedIds =
                selectionRepository.findRejectedTranslatorIds(
                        orderId
                );

        List<Map<String, Object>> candidates =
                new ArrayList<>();

        for (Translator translator : translators) {

            if (rejectedIds.contains(translator.getId())) {
                continue;
            }

            candidates.add(
                    Map.of(
                            "id", translator.getId(),
                            "fullName", translator.getFullName(),
                            "active", translator.isActive(),
                            "available", translator.isAvailable(),
                            "experienceYears",
                            translator.getExperienceYears(),
                            "pagesPerDay",
                            translator.getPagesPerDay(),
                            "activeOrders",
                            selectionRepository.countActiveOrders(
                                    translator.getId()
                            ),
                            "languagePairs",
                            translator.getLanguagePairs()
                                    .stream()
                                    .map(pair -> Map.of(
                                            "sourceLanguageId",
                                            pair.sourceLanguageId(),
                                            "targetLanguageId",
                                            pair.targetLanguageId()
                                    ))
                                    .toList(),
                            "specializationIds",
                            translator.getSpecializations()
                                    .stream()
                                    .map(Specialization::id)
                                    .toList()
                    )
            );
        }

        TranslatorCandidate[] result = gson.fromJson(
                pythonService.execute(
                        "rankTranslators",
                        Map.of(
                                "translators", candidates,
                                "sourceLanguageId",
                                order.sourceLanguageId(),
                                "targetLanguageId",
                                order.targetLanguageId(),
                                "specializationId",
                                order.specializationId(),
                                "pageCount",
                                order.pageCount()
                        )
                ),
                TranslatorCandidate[].class
        );

        return Arrays.asList(result);
    }
}