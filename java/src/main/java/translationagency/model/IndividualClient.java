package translationagency.model;

import java.time.OffsetDateTime;

public class IndividualClient extends Client {

    public IndividualClient(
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
    }

    @Override
    public String getDisplayName() {
        return getFullName();
    }

    @Override
    public String getClientType() {
        return "INDIVIDUAL";
    }

    @Override
    public String getClientTypeLabel() {
        return "Физическое лицо";
    }
}
