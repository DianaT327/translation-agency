package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import translationagency.dto.TranslatorProfileDto;
import translationagency.model.Translator;
import translationagency.repository.TranslatorRepository;
import translationagency.repository.TranslatorWorkRepository;

@Service
public class TranslatorProfileService {

    private final TranslatorRepository translatorRepository;
    private final TranslatorWorkRepository translatorWorkRepository;

    public TranslatorProfileService(
            TranslatorRepository translatorRepository,
            TranslatorWorkRepository translatorWorkRepository
    ) {
        this.translatorRepository = translatorRepository;
        this.translatorWorkRepository = translatorWorkRepository;
    }

    public Translator getProfile(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                .noneMatch(authority ->
                        authority.getAuthority().equals("ROLE_TRANSLATOR"))) {

            throw new AccessDeniedException("Доступ запрещён");
        }

        long translatorId = translatorWorkRepository
                .findTranslatorIdByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException("Переводчик не найден"));

        Translator translator = translatorRepository
                .findById(translatorId)
                .orElseThrow(() ->
                        new AccessDeniedException("Профиль не найден"));

        if (!translator.isActive()) {
            throw new AccessDeniedException("Учётная запись заблокирована");
        }

        return translator;
    }

    public TranslatorProfileDto getProfileDto(
            Authentication authentication
    ) {

        Translator translator = getProfile(authentication);

        TranslatorProfileDto dto = new TranslatorProfileDto();

        dto.setLastName(translator.getLastName());
        dto.setFirstName(translator.getFirstName());
        dto.setMiddleName(translator.getMiddleName());
        dto.setPhone(translator.getPhone());

        return dto;
    }

    public void updateProfile(
            TranslatorProfileDto dto,
            Authentication authentication
    ) {

        Translator translator = getProfile(authentication);

        String lastName = normalize(dto.getLastName());
        String firstName = normalize(dto.getFirstName());
        String middleName = normalize(dto.getMiddleName());
        String phone = normalize(dto.getPhone());

        if (lastName == null || firstName == null) {
            throw new IllegalArgumentException(
                    "Фамилия и имя обязательны для заполнения"
            );
        }

        if (lastName.length() > 100
                || firstName.length() > 100
                || (middleName != null && middleName.length() > 100)
                || (phone != null && phone.length() > 30)) {

            throw new IllegalArgumentException(
                    "Превышена допустимая длина персональных данных"
            );
        }

        boolean updated = translatorRepository.updatePersonalData(
                translator.getId(),
                lastName,
                firstName,
                middleName,
                phone
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Не удалось сохранить личные данные"
            );
        }
    }

    public void updateAvailability(
            boolean available,
            Authentication authentication
    ) {

        Translator translator = getProfile(authentication);

        boolean updated = translatorRepository.updateAvailability(
                translator.getId(),
                available
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Не удалось изменить доступность"
            );
        }
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}