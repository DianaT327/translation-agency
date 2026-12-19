package translationagency.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import translationagency.dto.LanguagePairDto;
import translationagency.dto.TranslatorCreateDto;
import translationagency.dto.TranslatorEditDto;
import translationagency.model.Language;
import translationagency.model.LanguagePair;
import translationagency.model.Specialization;
import translationagency.model.Translator;
import translationagency.repository.ReferenceRepository;
import translationagency.repository.TranslatorRepository;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class TranslatorService {

    private final TranslatorRepository translatorRepository;
    private final ReferenceRepository referenceRepository;
    private final PasswordEncoder passwordEncoder;

    public TranslatorService(
            TranslatorRepository translatorRepository,
            ReferenceRepository referenceRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.translatorRepository = translatorRepository;
        this.referenceRepository = referenceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Translator> getTranslators(
            String search,
            Boolean active,
            Boolean available,
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId
    ) {
        return translatorRepository.findAll(
                search,
                active,
                available,
                sourceLanguageId,
                targetLanguageId,
                specializationId
        );
    }

    public Translator getTranslator(long id) {
        return translatorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Переводчик не найден"
                ));
    }

    public List<Language> getLanguages() {
        return referenceRepository.findActiveLanguages();
    }

    public List<Specialization> getSpecializations() {
        return referenceRepository.findActiveSpecializations();
    }

    public TranslatorCreateDto getCreateDto() {

        TranslatorCreateDto dto = new TranslatorCreateDto();

        dto.getLanguagePairs().add(new LanguagePairDto());

        return dto;
    }

    public TranslatorEditDto getEditDto(long id) {

        Translator translator = getTranslator(id);

        TranslatorEditDto dto = new TranslatorEditDto();

        dto.setLastName(translator.getLastName());
        dto.setFirstName(translator.getFirstName());
        dto.setMiddleName(translator.getMiddleName());
        dto.setPhone(translator.getPhone());
        dto.setExperienceYears(translator.getExperienceYears());
        dto.setPagesPerDay(translator.getPagesPerDay());
        dto.setAvailable(translator.isAvailable());

        List<LanguagePairDto> pairs = new ArrayList<>();

        for (LanguagePair pair : translator.getLanguagePairs()) {

            pairs.add(new LanguagePairDto(
                    pair.sourceLanguageId(),
                    pair.targetLanguageId()
            ));
        }

        dto.setLanguagePairs(pairs);

        List<Long> specializationIds = new ArrayList<>();

        for (Specialization specialization :
                translator.getSpecializations()) {

            specializationIds.add(specialization.id());
        }

        dto.setSpecializationIds(specializationIds);

        return dto;
    }

    public long createTranslator(TranslatorCreateDto dto) {

        validatePassword(dto);

        String email = dto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (translatorRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Пользователь с такой электронной почтой уже существует"
            );
        }

        List<LanguagePair> pairs =
                validateLanguagePairs(dto.getLanguagePairs());

        List<Long> specializationIds =
                validateSpecializations(dto.getSpecializationIds());

        String passwordHash =
                passwordEncoder.encode(dto.getPassword());

        return translatorRepository.create(
                email,
                passwordHash,
                dto.getLastName().trim(),
                dto.getFirstName().trim(),
                normalizeOptional(dto.getMiddleName()),
                normalizeOptional(dto.getPhone()),
                dto.getExperienceYears(),
                dto.getPagesPerDay(),
                dto.isAvailable(),
                pairs,
                specializationIds
        );
    }

    public void updateTranslator(
            long id,
            TranslatorEditDto dto
    ) {

        getTranslator(id);

        List<LanguagePair> pairs =
                validateLanguagePairs(dto.getLanguagePairs());

        List<Long> specializationIds =
                validateSpecializations(dto.getSpecializationIds());

        boolean updated = translatorRepository.update(
                id,
                dto.getLastName().trim(),
                dto.getFirstName().trim(),
                normalizeOptional(dto.getMiddleName()),
                normalizeOptional(dto.getPhone()),
                dto.getExperienceYears(),
                dto.getPagesPerDay(),
                dto.isAvailable(),
                pairs,
                specializationIds
        );

        if (!updated) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Переводчик не найден"
            );
        }
    }

    public void updateActiveStatus(long id, boolean active) {

        getTranslator(id);

        if (!translatorRepository.updateActiveStatus(id, active)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Переводчик не найден"
            );
        }
    }

    public void updateAvailability(long id, boolean available) {

        getTranslator(id);

        if (!translatorRepository.updateAvailability(id, available)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Переводчик не найден"
            );
        }
    }

    private void validatePassword(TranslatorCreateDto dto) {

        if (!Objects.equals(
                dto.getPassword(),
                dto.getConfirmPassword()
        )) {
            throw new IllegalArgumentException(
                    "Пароли не совпадают"
            );
        }

        if (dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Пароль не должен превышать 72 байта"
            );
        }
    }

    private List<LanguagePair> validateLanguagePairs(
            List<LanguagePairDto> pairDtos
    ) {

        if (pairDtos == null || pairDtos.isEmpty()) {
            throw new IllegalArgumentException(
                    "Добавьте хотя бы одну языковую пару"
            );
        }

        Map<Long, Language> languages = new HashMap<>();

        for (Language language : getLanguages()) {
            languages.put(language.id(), language);
        }

        Set<String> uniquePairs = new HashSet<>();

        List<LanguagePair> result = new ArrayList<>();

        for (LanguagePairDto pairDto : pairDtos) {

            if (pairDto == null) {
                throw new IllegalArgumentException(
                        "Некорректная языковая пара"
                );
            }

            Long sourceId = pairDto.getSourceLanguageId();
            Long targetId = pairDto.getTargetLanguageId();

            if (sourceId == null || targetId == null) {
                throw new IllegalArgumentException(
                        "Выберите оба языка в каждой языковой паре"
                );
            }

            if (sourceId.equals(targetId)) {
                throw new IllegalArgumentException(
                        "Исходный язык и язык перевода должны различаться"
                );
            }

            Language source = languages.get(sourceId);
            Language target = languages.get(targetId);

            if (source == null || target == null) {
                throw new IllegalArgumentException(
                        "Выбран несуществующий или неактивный язык"
                );
            }

            String key = sourceId + ":" + targetId;

            if (!uniquePairs.add(key)) {
                throw new IllegalArgumentException(
                        "Языковые пары не должны повторяться"
                );
            }

            result.add(new LanguagePair(
                    source.id(),
                    source.name(),
                    target.id(),
                    target.name()
            ));
        }

        return result;
    }

    private List<Long> validateSpecializations(
            List<Long> specializationIds
    ) {

        if (specializationIds == null ||
                specializationIds.isEmpty()) {

            throw new IllegalArgumentException(
                    "Выберите хотя бы одну специализацию"
            );
        }

        Set<Long> activeIds = new HashSet<>();

        for (Specialization specialization :
                getSpecializations()) {

            activeIds.add(specialization.id());
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();

        for (Long id : specializationIds) {

            if (!activeIds.contains(id)) {
                throw new IllegalArgumentException(
                        "Выбрана несуществующая или неактивная специализация"
                );
            }

            uniqueIds.add(id);
        }

        return new ArrayList<>(uniqueIds);
    }

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
