package translationagency.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ClientEditDto {

    @NotBlank(message = "Укажите фамилию")
    @Size(max = 100, message = "Фамилия слишком длинная")
    private String lastName;

    @NotBlank(message = "Укажите имя")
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
}
