
package translationagency.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final DatabaseConnection databaseConnection;
    private final PasswordEncoder passwordEncoder;
    private final String managerEmail;
    private final String managerPassword;

    public DatabaseInitializer(
            DatabaseConnection databaseConnection,
            PasswordEncoder passwordEncoder,
            @Value("${manager.email}") String managerEmail,
            @Value("${manager.password}") String managerPassword
    ) {
        this.databaseConnection = databaseConnection;
        this.passwordEncoder = passwordEncoder;
        this.managerEmail = managerEmail;
        this.managerPassword = managerPassword;
    }

    @Override
    public void run(String... args) throws Exception {
        checkConnection();
        createManager();
    }

    private void checkConnection() throws SQLException {

        String sql = "SELECT current_database(), current_user";

        try (
                Connection connection = databaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            if (resultSet.next()) {
                System.out.println("Подключение к PostgreSQL успешно!");
                System.out.println("База данных: " + resultSet.getString(1));
                System.out.println("Пользователь: " + resultSet.getString(2));
            }
        }
    }

    private void createManager() throws SQLException {

        String checkSql = """
                SELECT role
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        String insertSql = """
                INSERT INTO users (email, password_hash, role)
                VALUES (?, ?, 'MANAGER')
                """;

        try (Connection connection = databaseConnection.getConnection()) {

            try (PreparedStatement statement =
                         connection.prepareStatement(checkSql)) {

                statement.setString(1, managerEmail.trim());

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (resultSet.next()) {

                        if (!"MANAGER".equals(resultSet.getString("role"))) {
                            throw new IllegalStateException(
                                    "Email менеджера уже занят другой ролью"
                            );
                        }

                        System.out.println("Учётная запись менеджера уже существует.");
                        return;
                    }
                }
            }

            if (managerPassword.length() < 12) {
                throw new IllegalStateException(
                        "Пароль менеджера должен содержать не менее 12 символов"
                );
            }

            String passwordHash = passwordEncoder.encode(managerPassword);

            try (PreparedStatement statement =
                         connection.prepareStatement(insertSql)) {

                statement.setString(1, managerEmail.trim());
                statement.setString(2, passwordHash);

                statement.executeUpdate();

                System.out.println("Учётная запись менеджера успешно создана.");
            }
        }
    }
}
