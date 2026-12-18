package translationagency.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import translationagency.config.DatabaseConnection;
import translationagency.dto.RegistrationDto;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Objects;

@Service
public class RegistrationService {

    private final DatabaseConnection databaseConnection;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(
            DatabaseConnection databaseConnection,
            PasswordEncoder passwordEncoder
    ) {
        this.databaseConnection = databaseConnection;
        this.passwordEncoder = passwordEncoder;
    }

    public void register(RegistrationDto dto) {

        validateRegistration(dto);

        String email = dto.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String passwordHash =
                passwordEncoder.encode(dto.getPassword());

        String userSql = """
                INSERT INTO users (email, password_hash, role)
                VALUES (?, ?, 'CLIENT')
                RETURNING id
                """;

        String clientSql = """
                INSERT INTO clients (
                    user_id,
                    last_name,
                    first_name,
                    middle_name,
                    phone,
                    client_type,
                    organization_name,
                    inn
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                if (emailExists(connection, email)) {
                    throw new IllegalArgumentException(
                            "Пользователь с такой электронной почтой уже существует"
                    );
                }

                long userId;

                try (PreparedStatement statement =
                             connection.prepareStatement(userSql)) {

                    statement.setString(1, email);
                    statement.setString(2, passwordHash);

                    try (ResultSet resultSet =
                                 statement.executeQuery()) {

                        if (!resultSet.next()) {
                            throw new SQLException(
                                    "Не удалось получить идентификатор пользователя"
                            );
                        }

                        userId = resultSet.getLong("id");
                    }
                }

                boolean legalEntity =
                        "LEGAL_ENTITY".equals(dto.getClientType());

                try (PreparedStatement statement =
                             connection.prepareStatement(clientSql)) {

                    statement.setLong(1, userId);
                    statement.setString(2, dto.getLastName().trim());
                    statement.setString(3, dto.getFirstName().trim());
                    statement.setString(4, normalize(dto.getMiddleName()));
                    statement.setString(5, normalize(dto.getPhone()));
                    statement.setString(6, dto.getClientType());

                    statement.setString(
                            7,
                            legalEntity
                                    ? normalize(dto.getOrganizationName())
                                    : null
                    );

                    statement.setString(
                            8,
                            legalEntity
                                    ? normalize(dto.getInn())
                                    : null
                    );

                    statement.executeUpdate();
                }

                connection.commit();

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();

                throw exception;
            }

        } catch (SQLException exception) {

            if ("23505".equals(exception.getSQLState())) {
                throw new IllegalArgumentException(
                        "Пользователь с такой электронной почтой уже существует"
                );
            }

            throw new IllegalStateException(
                    "Не удалось зарегистрировать клиента",
                    exception
            );
        }
    }

    private void validateRegistration(RegistrationDto dto) {

        if (!Objects.equals(
                dto.getPassword(),
                dto.getConfirmPassword()
        )) {
            throw new IllegalArgumentException(
                    "Пароли не совпадают"
            );
        }

        if (dto.getPassword() == null
                || dto.getPassword()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Пароль отсутствует или превышает 72 байта"
            );
        }

        if (!"INDIVIDUAL".equals(dto.getClientType())
                && !"LEGAL_ENTITY".equals(dto.getClientType())) {

            throw new IllegalArgumentException(
                    "Недопустимый тип клиента"
            );
        }

        if ("LEGAL_ENTITY".equals(dto.getClientType())
                && normalize(dto.getOrganizationName()) == null) {

            throw new IllegalArgumentException(
                    "Введите название организации"
            );
        }
    }

    private boolean emailExists(
            Connection connection,
            String email
    ) throws SQLException {

        String sql = """
                SELECT 1
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet =
                         statement.executeQuery()) {

                return resultSet.next();
            }
        }
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
