package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import translationagency.model.OrderOffer;
import translationagency.repository.TranslatorOfferRepository;

import java.util.List;

@Service
public class TranslatorOfferService {

    private final TranslatorOfferRepository offerRepository;

    public TranslatorOfferService(
            TranslatorOfferRepository offerRepository
    ) {
        this.offerRepository = offerRepository;
    }

    public List<OrderOffer> getOffers(
            Authentication authentication
    ) {

        requireTranslator(authentication);

        return offerRepository.findByEmail(
                authentication.getName()
        );
    }

    public void respondToOffer(
            long offerId,
            boolean accepted,
            String comment,
            Authentication authentication
    ) {

        requireTranslator(authentication);

        if (comment != null) {

            comment = comment.trim();

            if (comment.length() > 2000) {

                throw new IllegalArgumentException(
                        "Комментарий не должен превышать 2000 символов"
                );
            }

            if (comment.isBlank()) {
                comment = null;
            }
        }

        boolean updated = offerRepository.respondToOffer(
                offerId,
                authentication.getName(),
                accepted,
                comment
        );

        if (!updated) {

            throw new IllegalArgumentException(
                    "Предложение недоступно или уже обработано"
            );
        }
    }

    private void requireTranslator(
            Authentication authentication
    ) {

        boolean translator = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_TRANSLATOR")
                );

        if (!translator) {

            throw new AccessDeniedException(
                    "Операция доступна только переводчикам"
            );
        }
    }
}