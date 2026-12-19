
package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.Client;
import translationagency.model.IndividualClient;
import translationagency.model.LegalEntityClient;

import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcClientRepository implements ClientRepository {

    private final DatabaseConnection databaseConnection;

    private static final String SELECT_CLIENTS = """
            SELECT
                c.id,
                c.user_id,
                c.last_name,
                c.first_name,
                c.middle_name,
                c.phone,
                c.client_type,
                c.organization_name,
                c.inn,
                u.email,
                u.is_active,
                u.created_at
            FROM clients c
            JOIN users u ON u.id = c.user_id
            """;

    public JdbcClientRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public List<Client> findAll(
            String search,
            String clientType,
            Boolean active
    ) {

        StringBuilder sql = new StringBuilder(SELECT_CLIENTS);

        sql.append(" WHERE u.role = 'CLIENT'");

        List<Object> parameters = new ArrayList<>();

        if (search != null && !search.isBlank()) {

            sql.append("""
                     AND (
                        CONCAT_WS(' ', c.last_name,
                            c.first_name, c.middle_name) ILIKE ?
                        OR u.email ILIKE ?
                        OR c.organization_name ILIKE ?
                        OR c.inn ILIKE ?
                        OR c.phone ILIKE ?
                     )
                    """);

            String pattern = "%" + search.trim() + "%";

            for (int i = 0; i < 5; i++) {
                parameters.add(pattern);
            }
        }

        if (clientType != null && !clientType.isBlank()) {
            sql.append(" AND c.client_type = ?");
            parameters.add(clientType);
        }

        if (active != null) {
            sql.append(" AND u.is_active = ?");
            parameters.add(active);
        }

        sql.append(" ORDER BY u.created_at DESC, c.id DESC");

        List<Client> clients = new ArrayList<>();

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql.toString())
        ) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    clients.add(mapClient(resultSet));
                }
            }

            return clients;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка получения списка клиентов",
                    exception
            );
        }
    }

    @Override
    public Optional<Client> findById(long id) {

        String sql = SELECT_CLIENTS
                + " WHERE c.id = ? AND u.role = 'CLIENT'";

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapClient(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка получения клиента",
                    exception
            );
        }
    }

    @Override
    public boolean update(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String organizationName,
            String inn
    ) {

        String sql = """
                UPDATE clients
                SET last_name = ?,
                    first_name = ?,
                    middle_name = ?,
                    phone = ?,
                    organization_name = CASE
                        WHEN client_type = 'LEGAL_ENTITY'
                        THEN ?
                        ELSE NULL
                    END,
                    inn = CASE
                        WHEN client_type = 'LEGAL_ENTITY'
                        THEN ?
                        ELSE NULL
                    END
                WHERE id = ?
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, lastName);
            statement.setString(2, firstName);
            statement.setString(3, middleName);
            statement.setString(4, phone);
            statement.setString(5, organizationName);
            statement.setString(6, inn);
            statement.setLong(7, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка обновления данных клиента",
                    exception
            );
        }
    }

    @Override
    public boolean updateActiveStatus(long id, boolean active) {

        String sql = """
                UPDATE users
                SET is_active = ?
                WHERE id = (
                    SELECT user_id
                    FROM clients
                    WHERE id = ?
                )
                AND role = 'CLIENT'
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setBoolean(1, active);
            statement.setLong(2, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка изменения статуса клиента",
                    exception
            );
        }
    }

    private Client mapClient(ResultSet resultSet)
            throws SQLException {

        long id = resultSet.getLong("id");
        long userId = resultSet.getLong("user_id");

        String lastName = resultSet.getString("last_name");
        String firstName = resultSet.getString("first_name");
        String middleName = resultSet.getString("middle_name");
        String email = resultSet.getString("email");
        String phone = resultSet.getString("phone");

        boolean active = resultSet.getBoolean("is_active");

        OffsetDateTime createdAt = resultSet.getObject(
                "created_at",
                OffsetDateTime.class
        );

        String clientType = resultSet.getString("client_type");

        return switch (clientType) {

            case "INDIVIDUAL" -> new IndividualClient(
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

            case "LEGAL_ENTITY" -> new LegalEntityClient(
                    id,
                    userId,
                    lastName,
                    firstName,
                    middleName,
                    email,
                    phone,
                    active,
                    createdAt,
                    resultSet.getString("organization_name"),
                    resultSet.getString("inn")
            );

            default -> throw new IllegalStateException(
                    "Неизвестный тип клиента: " + clientType
            );
        };
    }
}
