package translationagency.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public class Translator {

    private final long id;
    private final long userId;
    private final String lastName;
    private final String firstName;
    private final String middleName;
    private final String email;
    private final String phone;
    private final int experienceYears;
    private final BigDecimal pagesPerDay;
    private final boolean available;
    private final boolean active;
    private final OffsetDateTime createdAt;
    private final List<LanguagePair> languagePairs;
    private final List<Specialization> specializations;

    public Translator(
            long id,
            long userId,
            String lastName,
            String firstName,
            String middleName,
            String email,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available,
            boolean active,
            OffsetDateTime createdAt,
            List<LanguagePair> languagePairs,
            List<Specialization> specializations
    ) {
        this.id = id;
        this.userId = userId;
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.email = email;
        this.phone = phone;
        this.experienceYears = experienceYears;
        this.pagesPerDay = pagesPerDay;
        this.available = available;
        this.active = active;
        this.createdAt = createdAt;
        this.languagePairs = List.copyOf(languagePairs);
        this.specializations = List.copyOf(specializations);
    }

    public String getFullName() {
        String fullName = lastName + " " + firstName;

        if (middleName != null && !middleName.isBlank()) {
            fullName += " " + middleName;
        }

        return fullName;
    }

    public boolean isAssignable() {
        return active && available;
    }

    public long getId() {
        return id;
    }

    public long getUserId() {
        return userId;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public BigDecimal getPagesPerDay() {
        return pagesPerDay;
    }

    public boolean isAvailable() {
        return available;
    }

    public boolean isActive() {
        return active;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public List<LanguagePair> getLanguagePairs() {
        return languagePairs;
    }

    public List<Specialization> getSpecializations() {
        return specializations;
    }
}
