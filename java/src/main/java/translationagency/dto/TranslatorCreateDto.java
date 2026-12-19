package translationagency.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TranslatorCreateDto extends TranslatorEditDto {

    @NotBlank(message = "Укажите электронную почту")
    @Email(message = "Некорректный адрес электронной почты")
    @Size(max = 255, message = "Электронная почта слишком длинная")
    private String email;

    @NotBlank(message = "Укажите пароль")
    @Size(
            min = 8,
            max = 72,
            message = "Пароль должен содержать от 8 до 72 символов"
    )
    private String password;

    @NotBlank(message = "Подтвердите пароль")
    @Size(max = 72, message = "Пароль слишком длинный")
    private String confirmPassword;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }
}
