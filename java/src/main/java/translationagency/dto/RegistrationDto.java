package translationagency.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegistrationDto {

    @NotBlank(message = "Выберите тип клиента")
    @Pattern(
            regexp = "INDIVIDUAL|LEGAL_ENTITY",
            message = "Недопустимый тип клиента"
    )
    private String clientType = "INDIVIDUAL";

    @NotBlank(message = "Введите фамилию")
    @Size(max = 100, message = "Фамилия слишком длинная")
    private String lastName;

    @NotBlank(message = "Введите имя")
    @Size(max = 100, message = "Имя слишком длинное")
    private String firstName;

    @Size(max = 100, message = "Отчество слишком длинное")
    private String middleName;

    @Size(max = 30, message = "Номер телефона слишком длинный")
    private String phone;

    @Size(max = 255, message = "Название организации слишком длинное")
    private String organizationName;

    @Pattern(
            regexp = "^([0-9]{10}|[0-9]{12})?$",
            message = "ИНН должен содержать 10 или 12 цифр"
    )
    private String inn;

    @NotBlank(message = "Введите электронную почту")
    @Email(message = "Введите корректную электронную почту")
    @Size(max = 255, message = "Электронная почта слишком длинная")
    private String email;

    @NotBlank(message = "Введите пароль")
    @Size(
            min = 8,
            max = 72,
            message = "Пароль должен содержать от 8 до 72 символов"
    )
    private String password;

    @NotBlank(message = "Подтвердите пароль")
    @Size(max = 72, message = "Пароль слишком длинный")
    private String confirmPassword;

    public String getClientType() {
        return clientType;
    }

    public void setClientType(String clientType) {
        this.clientType = clientType;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        this.middleName = middleName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public void setOrganizationName(String organizationName) {
        this.organizationName = organizationName;
    }

    public String getInn() {
        return inn;
    }

    public void setInn(String inn) {
        this.inn = inn;
    }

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
