package translationagency.model;

import java.time.OffsetDateTime;

public class LegalEntityClient extends Client {

    private final String organizationName;
    private final String inn;

    public LegalEntityClient(
            long id,
            long userId,
            String lastName,
            String firstName,
            String middleName,
            String email,
            String phone,
            boolean active,
            OffsetDateTime createdAt,
            String organizationName,
            String inn
    ) {
        super(
                id,
                userId,
                lastName,
                firstName,
                middleName,
                email,
                phone,
                active,
                createdAt
        );

        this.organizationName = organizationName;
        this.inn = inn;
    }

    @Override
    public String getDisplayName() {
        return organizationName;
    }

    @Override
    public String getClientType() {
        return "LEGAL_ENTITY";
    }

    @Override
    public String getClientTypeLabel() {
        return "Юридическое лицо";
    }

    public String getOrganizationName() {
        return organizationName;
    }

    public String getInn() {
        return inn;
    }
}
