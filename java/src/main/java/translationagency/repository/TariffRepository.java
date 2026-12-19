package translationagency.repository;

import translationagency.model.Tariff;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TariffRepository {

    List<Tariff> findAll(
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId,
            Boolean active
    );

    Optional<Tariff> findById(long id);

    Optional<Tariff> findActiveTariff(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    );

    boolean exists(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    );

    long create(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId,
            BigDecimal pricePerPage,
            BigDecimal urgencyMultiplier,
            BigDecimal minimumPrice,
            boolean active
    );

    boolean update(
            long id,
            BigDecimal pricePerPage,
            BigDecimal urgencyMultiplier,
            BigDecimal minimumPrice
    );

    boolean updateActiveStatus(long id, boolean active);
}
