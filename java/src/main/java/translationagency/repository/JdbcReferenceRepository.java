package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.Language;
import translationagency.model.Specialization;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class JdbcReferenceRepository implements ReferenceRepository {

    private final DatabaseConnection databaseConnection;

    public JdbcReferenceRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public List<Language> findAllLanguages() {
        return findLanguages(false);
    }

    @Override
    public List<Language> findActiveLanguages() {
        return findLanguages(true);
    }

    @Override
    public List<Specialization> findAllSpecializations() {
        return findSpecializations(false);
    }

    @Override
    public List<Specialization> findActiveSpecializations() {
        return findSpecializations(true);
    }

    private List<Language> findLanguages(boolean activeOnly) {

        String sql = """
                SELECT id, name, code, is_active
                FROM languages
                """;

        if (activeOnly) {
            sql += " WHERE is_active = TRUE";
        }

        sql += " ORDER BY name";

        List<Language> languages = new ArrayList<>();

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                languages.add(new Language(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("code"),
                        resultSet.getBoolean("is_active")
                ));
            }

            return languages;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка получения списка языков",
                    exception
            );
        }
    }

    private List<Specialization> findSpecializations(
            boolean activeOnly
    ) {

        String sql = """
                SELECT id, name, description, is_active
                FROM specializations
                """;

        if (activeOnly) {
            sql += " WHERE is_active = TRUE";
        }

        sql += " ORDER BY name";

        List<Specialization> specializations = new ArrayList<>();

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {

                specializations.add(new Specialization(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("description"),
                        resultSet.getBoolean("is_active")
                ));
            }

            return specializations;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка получения списка специализаций",
                    exception
            );
        }
    }
}
