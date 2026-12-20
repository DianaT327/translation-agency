package translationagency.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import translationagency.dto.ClientProfileDto;
import translationagency.model.Client;
import translationagency.model.LegalEntityClient;
import translationagency.repository.ClientRepository;
import translationagency.repository.OrderRepository;

@Service
public class ClientProfileService {

    private final ClientRepository clientRepository;
    private final OrderRepository orderRepository;

    public ClientProfileService(
            ClientRepository clientRepository,
            OrderRepository orderRepository
    ) {
        this.clientRepository = clientRepository;
        this.orderRepository = orderRepository;
    }

    public Client getProfile(Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                .noneMatch(authority ->
                        authority.getAuthority().equals("ROLE_CLIENT")
                )) {

            throw new AccessDeniedException(
                    "Недостаточно прав для просмотра профиля"
            );
        }

        long clientId = orderRepository
                .findClientIdByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Профиль клиента не найден"
                ));

        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Профиль клиента не найден"
                ));

        if (!client.isActive()) {
            throw new AccessDeniedException(
                    "Учётная запись заблокирована"
            );
        }

        return client;
    }

    public ClientProfileDto getProfileDto(
            Authentication authentication
    ) {

        Client client = getProfile(authentication);

        ClientProfileDto dto = new ClientProfileDto();

        dto.setLastName(client.getLastName());
        dto.setFirstName(client.getFirstName());
        dto.setMiddleName(client.getMiddleName());
        dto.setPhone(client.getPhone());

        if (client instanceof LegalEntityClient legalEntity) {

            dto.setOrganizationName(
                    legalEntity.getOrganizationName()
            );

            dto.setInn(legalEntity.getInn());
        }

        return dto;
    }

    public void updateProfile(
            ClientProfileDto dto,
            Authentication authentication
    ) {

        Client client = getProfile(authentication);

        String lastName = normalize(dto.getLastName());
        String firstName = normalize(dto.getFirstName());
        String middleName = normalize(dto.getMiddleName());
        String phone = normalize(dto.getPhone());

        if (lastName == null || firstName == null) {

            throw new IllegalArgumentException(
                    "Фамилия и имя обязательны для заполнения"
            );
        }

        String organizationName = null;
        String inn = null;

        if (client instanceof LegalEntityClient) {

            organizationName = normalize(
                    dto.getOrganizationName()
            );

            inn = normalize(dto.getInn());

            if (organizationName == null) {

                throw new IllegalArgumentException(
                        "Введите наименование организации"
                );
            }

            if (inn != null
                    && !inn.matches("[0-9]{10}|[0-9]{12}")) {

                throw new IllegalArgumentException(
                        "ИНН должен содержать 10 или 12 цифр"
                );
            }
        }

        boolean updated = clientRepository.update(
                client.getId(),
                lastName,
                firstName,
                middleName,
                phone,
                organizationName,
                inn
        );

        if (!updated) {

            throw new IllegalStateException(
                    "Не удалось обновить профиль клиента"
            );
        }
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}