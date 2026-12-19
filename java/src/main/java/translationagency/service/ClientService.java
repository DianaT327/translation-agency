package translationagency.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import translationagency.dto.ClientEditDto;
import translationagency.model.Client;
import translationagency.model.LegalEntityClient;
import translationagency.repository.ClientRepository;

import java.util.List;

@Service
public class ClientService {

    private final ClientRepository clientRepository;

    public ClientService(ClientRepository clientRepository) {
        this.clientRepository = clientRepository;
    }

    public List<Client> getClients(
            String search,
            String clientType,
            Boolean active
    ) {

        if (clientType != null
                && !clientType.isBlank()
                && !clientType.equals("INDIVIDUAL")
                && !clientType.equals("LEGAL_ENTITY")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Некорректный тип клиента"
            );
        }

        return clientRepository.findAll(
                search,
                clientType,
                active
        );
    }

    public Client getClient(long id) {

        return clientRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Клиент не найден"
                ));
    }

    public ClientEditDto getEditDto(long id) {

        Client client = getClient(id);

        ClientEditDto dto = new ClientEditDto();

        dto.setLastName(client.getLastName());
        dto.setFirstName(client.getFirstName());
        dto.setMiddleName(client.getMiddleName());
        dto.setPhone(client.getPhone());

        if (client instanceof LegalEntityClient legalClient) {

            dto.setOrganizationName(
                    legalClient.getOrganizationName()
            );

            dto.setInn(legalClient.getInn());
        }

        return dto;
    }

    public void updateClient(long id, ClientEditDto dto) {

        Client client = getClient(id);

        String organizationName = null;
        String inn = null;

        if (client instanceof LegalEntityClient) {

            organizationName = normalize(
                    dto.getOrganizationName()
            );

            inn = normalize(dto.getInn());

            if (organizationName == null) {
                throw new IllegalArgumentException(
                        "Укажите название организации"
                );
            }
        }

        boolean updated = clientRepository.update(
                id,
                dto.getLastName().trim(),
                dto.getFirstName().trim(),
                normalize(dto.getMiddleName()),
                normalize(dto.getPhone()),
                organizationName,
                inn
        );

        if (!updated) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Клиент не найден"
            );
        }
    }

    public void updateActiveStatus(long id, boolean active) {

        getClient(id);

        boolean updated = clientRepository.updateActiveStatus(
                id,
                active
        );

        if (!updated) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Клиент не найден"
            );
        }
    }

    public long countClients() {

        return clientRepository.findAll(
                null,
                null,
                null
        ).size();
    }

    public long countClientsByType(String clientType) {

        return getClients(
                null,
                clientType,
                null
        ).size();
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
