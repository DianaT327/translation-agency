package translationagency.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class TranslatorEditDto {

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

    @NotNull(message = "Укажите опыт работы")
    @Min(value = 0, message = "Опыт не может быть отрицательным")
    @Max(value = 80, message = "Укажите корректный опыт работы")
    private Integer experienceYears = 0;

    @NotNull(message = "Укажите производительность")
    @DecimalMin(
            value = "0.01",
            message = "Производительность должна быть больше нуля"
    )
    @Digits(
            integer = 4,
            fraction = 2,
            message = "Допускается не более двух знаков после запятой"
    )
    private BigDecimal pagesPerDay = new BigDecimal("5.00");

    private boolean available = true;

    @NotEmpty(message = "Добавьте хотя бы одну языковую пару")
    @Size(max = 56, message = "Слишком много языковых пар")
    private List<@NotNull @Valid LanguagePairDto> languagePairs =
            new ArrayList<>();

    @NotEmpty(message = "Выберите хотя бы одну специализацию")
    private List<@NotNull @Positive Long> specializationIds =
            new ArrayList<>();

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

    public Integer getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(Integer experienceYears) {
        this.experienceYears = experienceYears;
    }

    public BigDecimal getPagesPerDay() {
        return pagesPerDay;
    }

    public void setPagesPerDay(BigDecimal pagesPerDay) {
        this.pagesPerDay = pagesPerDay;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public List<LanguagePairDto> getLanguagePairs() {
        return languagePairs;
    }

    public void setLanguagePairs(List<LanguagePairDto> languagePairs) {
        this.languagePairs = languagePairs;
    }

    public List<Long> getSpecializationIds() {
        return specializationIds;
    }

    public void setSpecializationIds(List<Long> specializationIds) {
        this.specializationIds = specializationIds;
    }
}
