package translationagency.model;

import java.time.OffsetDateTime;

public abstract class Client {

    private final long id;
    private final long userId;
    private final String lastName;
    private final String firstName;
    private final String middleName;
    private final String email;
    private final String phone;
    private final boolean active;
    private final OffsetDateTime createdAt;

    protected Client(
            long id,
            long userId,
            String lastName,
            String firstName,
            String middleName,
            String email,
            String phone,
            boolean active,
            OffsetDateTime createdAt
    ) {
        this.id = id;
        this.userId = userId;
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.email = email;
        this.phone = phone;
        this.active = active;
        this.createdAt = createdAt;
    }

    public String getFullName() {

        String fullName = lastName + " " + firstName;

        if (middleName != null && !middleName.isBlank()) {
            fullName += " " + middleName;
        }

        return fullName;
    }

    public abstract String getDisplayName();

    public abstract String getClientType();

    public abstract String getClientTypeLabel();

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

    public boolean isActive() {
        return active;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
