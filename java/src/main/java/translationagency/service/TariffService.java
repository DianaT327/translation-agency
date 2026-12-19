package translationagency.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import translationagency.dto.TariffCreateDto;
import translationagency.dto.TariffEditDto;
import translationagency.model.Language;
import translationagency.model.Specialization;
import translationagency.model.Tariff;
import translationagency.repository.ReferenceRepository;
import translationagency.repository.TariffRepository;

import java.util.List;
import java.util.Objects;

@Service
public class TariffService {

    private final TariffRepository tariffRepository;
    private final ReferenceRepository referenceRepository;

    public TariffService(
            TariffRepository tariffRepository,
            ReferenceRepository referenceRepository
    ) {
        this.tariffRepository = tariffRepository;
        this.referenceRepository = referenceRepository;
    }

    public List<Tariff> getTariffs(
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId,
            Boolean active
    ) {
        return tariffRepository.findAll(
                sourceLanguageId,
                targetLanguageId,
                specializationId,
                active
        );
    }

    public Tariff getTariff(long id) {
        return tariffRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Тариф не найден"
                ));
    }

    public Tariff getActiveTariff(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    ) {
        return tariffRepository.findActiveTariff(
                sourceLanguageId,
                targetLanguageId,
                specializationId
        ).orElseThrow(() -> new IllegalArgumentException(
                "Для выбранного направления и специализации "
                        + "нет действующего тарифа"
        ));
    }

    public List<Language> getLanguages() {
        return referenceRepository.findActiveLanguages();
    }

    public List<Specialization> getSpecializations() {
        return referenceRepository.findActiveSpecializations();
    }

    public TariffCreateDto getCreateDto() {
        return new TariffCreateDto();
    }

    public TariffEditDto getEditDto(long id) {

        Tariff tariff = getTariff(id);

        TariffEditDto dto = new TariffEditDto();

        dto.setPricePerPage(tariff.pricePerPage());
        dto.setUrgencyMultiplier(tariff.urgencyMultiplier());
        dto.setMinimumPrice(tariff.minimumPrice());

        return dto;
    }

    public long createTariff(TariffCreateDto dto) {

        validateDirection(dto);

        if (tariffRepository.exists(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId(),
                dto.getSpecializationId()
        )) {
            throw new IllegalArgumentException(
                    "Тариф для выбранного направления "
                            + "и специализации уже существует"
            );
        }

        return tariffRepository.create(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId(),
                dto.getSpecializationId(),
                dto.getPricePerPage(),
                dto.getUrgencyMultiplier(),
                dto.getMinimumPrice(),
                dto.isActive()
        );
    }

    public void updateTariff(long id, TariffEditDto dto) {

        getTariff(id);

        boolean updated = tariffRepository.update(
                id,
                dto.getPricePerPage(),
                dto.getUrgencyMultiplier(),
                dto.getMinimumPrice()
        );

        if (!updated) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Тариф не найден"
            );
        }
    }

    public void updateActiveStatus(long id, boolean active) {

        Tariff tariff = getTariff(id);

        if (active) {
            validateReferences(
                    tariff.sourceLanguageId(),
                    tariff.targetLanguageId(),
                    tariff.specializationId()
            );
        }

        if (!tariffRepository.updateActiveStatus(id, active)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Тариф не найден"
            );
        }
    }

    private void validateDirection(TariffCreateDto dto) {

        if (dto.getSourceLanguageId() == null
                || dto.getTargetLanguageId() == null
                || dto.getSpecializationId() == null) {

            throw new IllegalArgumentException(
                    "Заполните языковую пару и специализацию"
            );
        }

        if (Objects.equals(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId()
        )) {
            throw new IllegalArgumentException(
                    "Исходный язык и язык перевода должны различаться"
            );
        }

        validateReferences(
                dto.getSourceLanguageId(),
                dto.getTargetLanguageId(),
                dto.getSpecializationId()
        );
    }

    private void validateReferences(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    ) {

        List<Language> languages = getLanguages();

        boolean sourceExists = languages.stream()
                .anyMatch(language ->
                        language.id() == sourceLanguageId);

        boolean targetExists = languages.stream()
                .anyMatch(language ->
                        language.id() == targetLanguageId);

        if (!sourceExists || !targetExists) {
            throw new IllegalArgumentException(
                    "Выбранный язык не существует или неактивен"
            );
        }

        boolean specializationExists = getSpecializations()
                .stream()
                .anyMatch(specialization ->
                        specialization.id() == specializationId);

        if (!specializationExists) {
            throw new IllegalArgumentException(
                    "Выбранная специализация не существует или неактивна"
            );
        }
    }
}
