package translationagency.repository;

import translationagency.model.Client;

import java.util.List;
import java.util.Optional;

public interface ClientRepository {

    List<Client> findAll(
            String search,
            String clientType,
            Boolean active
    );

    Optional<Client> findById(long id);

    boolean update(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String organizationName,
            String inn
    );

    boolean updateActiveStatus(
            long id,
            boolean active
    );
}
