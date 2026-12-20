package translationagency.repository;

import translationagency.model.Translator;
import translationagency.model.LanguagePair;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TranslatorRepository {

    List<Translator> findAll(
            String search,
            Boolean active,
            Boolean available,
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId
    );

    Optional<Translator> findById(long id);

    boolean existsByEmail(String email);

    long create(
            String email,
            String passwordHash,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available,
            List<LanguagePair> languagePairs,
            List<Long> specializationIds
    );

    boolean update(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available,
            List<LanguagePair> languagePairs,
            List<Long> specializationIds
    );

    boolean updateActiveStatus(
            long id,
            boolean active
    );

    boolean updatePersonalData(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone
    );

    boolean updateAvailability(
            long id,
            boolean available
    );
}
