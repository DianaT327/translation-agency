package translationagency.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final DatabaseConnection databaseConnection;

    public DatabaseInitializer(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public void run(String... args) throws Exception {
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
}
