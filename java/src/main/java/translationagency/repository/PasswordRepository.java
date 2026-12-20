package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class PasswordRepository {

    private final DatabaseConnection databaseConnection;

    public PasswordRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public Optional<String> findPasswordHash(String email) {

        String sql = """
                SELECT password_hash
                FROM users
                WHERE LOWER(email) = LOWER(?)
                  AND is_active = TRUE
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(
                            resultSet.getString("password_hash")
                    );
                }

                return Optional.empty();
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка получения хеша пароля",
                    exception
            );
        }
    }

    public boolean updatePasswordHash(
            String email,
            String currentHash,
            String newHash
    ) {

        String sql = """
                UPDATE users
                SET password_hash = ?
                WHERE LOWER(email) = LOWER(?)
                  AND password_hash = ?
                  AND is_active = TRUE
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, newHash);
            statement.setString(2, email);
            statement.setString(3, currentHash);

            return statement.executeUpdate() == 1;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка обновления пароля",
                    exception
            );
        }
    }
}