package translationagency.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import translationagency.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final DatabaseConnection databaseConnection;

    public CustomUserDetailsService(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        String sql = """
                SELECT email, password_hash, role, is_active
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, email.trim());

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    throw new UsernameNotFoundException(
                            "Пользователь не найден"
                    );
                }

                return User.builder()
                        .username(resultSet.getString("email"))
                        .password(resultSet.getString("password_hash"))
                        .roles(resultSet.getString("role"))
                        .disabled(!resultSet.getBoolean("is_active"))
                        .build();
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка получения пользователя из базы данных",
                    exception
            );
        }
    }
}
