package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import translationagency.dto.ChangePasswordDto;
import translationagency.repository.PasswordRepository;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordService {

    private final PasswordRepository passwordRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordService(
            PasswordRepository passwordRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.passwordRepository = passwordRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public void changePassword(
            ChangePasswordDto dto,
            Authentication authentication
    ) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Необходимо авторизоваться"
            );
        }

        boolean allowed = authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_CLIENT")
                                || authority.getAuthority()
                                .equals("ROLE_TRANSLATOR")
                );

        if (!allowed) {
            throw new AccessDeniedException(
                    "Недостаточно прав для смены пароля"
            );
        }

        String email = authentication.getName();

        String currentPassword = dto.getCurrentPassword();
        String newPassword = dto.getNewPassword();
        String confirmPassword = dto.getConfirmPassword();

        if (currentPassword == null || currentPassword.isBlank()
                || newPassword == null || newPassword.isBlank()
                || confirmPassword == null
                || confirmPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "Заполните все поля"
            );
        }

        if (newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Пароль должен содержать не менее 8 символов"
            );
        }

        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72
                || currentPassword.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new IllegalArgumentException(
                    "Длина пароля не должна превышать 72 байта"
            );
        }

        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Новый пароль и подтверждение не совпадают"
            );
        }

        String currentHash = passwordRepository
                .findPasswordHash(email)
                .orElseThrow(() -> new AccessDeniedException(
                        "Активная учётная запись не найдена"
                ));

        if (!passwordEncoder.matches(
                currentPassword,
                currentHash
        )) {

            throw new IllegalArgumentException(
                    "Текущий пароль указан неверно"
            );
        }

        if (passwordEncoder.matches(
                newPassword,
                currentHash
        )) {

            throw new IllegalArgumentException(
                    "Новый пароль должен отличаться от текущего"
            );
        }

        String newHash = passwordEncoder.encode(newPassword);

        boolean updated = passwordRepository.updatePasswordHash(
                email,
                currentHash,
                newHash
        );

        if (!updated) {
            throw new IllegalArgumentException(
                    "Не удалось изменить пароль. Повторите попытку"
            );
        }
    }
}