package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.LanguagePair;
import translationagency.model.Specialization;
import translationagency.model.Translator;

import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcTranslatorRepository implements TranslatorRepository {

    private final DatabaseConnection databaseConnection;

    private static final String SELECT_TRANSLATORS = """
            SELECT t.id, t.user_id, t.last_name, t.first_name,
                   t.middle_name, t.phone, t.experience_years,
                   t.pages_per_day, t.is_available,
                   u.email, u.is_active, u.created_at
            FROM translators t
            JOIN users u ON u.id = t.user_id
            WHERE u.role = 'TRANSLATOR'
            """;

    public JdbcTranslatorRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public List<Translator> findAll(
            String search,
            Boolean active,
            Boolean available,
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId
    ) {

        StringBuilder sql = new StringBuilder(SELECT_TRANSLATORS);
        List<Object> parameters = new ArrayList<>();

        if (search != null && !search.isBlank()) {

            sql.append(" ").append("""
                    AND (
                        CONCAT_WS(' ', t.last_name,
                            t.first_name, t.middle_name) ILIKE ?
                        OR u.email ILIKE ?
                        OR t.phone ILIKE ?
                    )
                    """);

            String pattern = "%" + search.trim() + "%";

            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
        }

        if (active != null) {
            sql.append(" AND u.is_active = ?");
            parameters.add(active);
        }

        if (available != null) {
            sql.append(" AND (t.is_available AND u.is_active) = ?");
            parameters.add(available);
        }

        if (sourceLanguageId != null || targetLanguageId != null) {

            sql.append(" ").append("""
                    AND EXISTS (
                        SELECT 1
                        FROM translator_language_pairs p
                        WHERE p.translator_id = t.id
                    """);

            if (sourceLanguageId != null) {
                sql.append(" AND p.source_language_id = ?");
                parameters.add(sourceLanguageId);
            }

            if (targetLanguageId != null) {
                sql.append(" AND p.target_language_id = ?");
                parameters.add(targetLanguageId);
            }

            sql.append(")");
        }

        if (specializationId != null) {

            sql.append(" ").append("""
                    AND EXISTS (
                        SELECT 1
                        FROM translator_specializations s
                        WHERE s.translator_id = t.id
                          AND s.specialization_id = ?
                    )
                    """);

            parameters.add(specializationId);
        }

        sql.append(" ORDER BY t.last_name, t.first_name, t.id");

        List<Translator> translators = new ArrayList<>();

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
                    translators.add(mapTranslator(
                            connection,
                            resultSet
                    ));
                }
            }

            return translators;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка получения списка переводчиков",
                    exception
            );
        }
    }

    @Override
    public Optional<Translator> findById(long id) {

        String sql = SELECT_TRANSLATORS + " AND t.id = ?";

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(
                            mapTranslator(connection, resultSet)
                    );
                }

                return Optional.empty();
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка получения переводчика",
                    exception
            );
        }
    }

    @Override
    public boolean existsByEmail(String email) {

        String sql = """
                SELECT 1
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """;

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка проверки электронной почты",
                    exception
            );
        }
    }

    @Override
    public long create(
            String email,
            String passwordHash,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available,
            List<LanguagePair> languagePairs,
            List<Long> specializationIds
    ) {

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                long userId = insertUser(
                        connection,
                        email,
                        passwordHash
                );

                long translatorId = insertTranslator(
                        connection,
                        userId,
                        lastName,
                        firstName,
                        middleName,
                        phone,
                        experienceYears,
                        pagesPerDay,
                        available
                );

                saveLanguagePairs(
                        connection,
                        translatorId,
                        languagePairs
                );

                saveSpecializations(
                        connection,
                        translatorId,
                        specializationIds
                );

                connection.commit();

                return translatorId;

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }

        } catch (SQLException exception) {

            if ("23505".equals(exception.getSQLState())) {
                throw new IllegalArgumentException(
                        "Электронная почта или связанные данные уже существуют",
                        exception
                );
            }

            throw new IllegalStateException(
                    "Ошибка создания переводчика",
                    exception
            );
        }
    }

    private long insertUser(
            Connection connection,
            String email,
            String passwordHash
    ) throws SQLException {

        String sql = """
                INSERT INTO users (email, password_hash, role)
                VALUES (?, ?, 'TRANSLATOR')
                RETURNING id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);
            statement.setString(2, passwordHash);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }

                throw new SQLException(
                        "Не удалось получить ID пользователя"
                );
            }
        }
    }

    private long insertTranslator(
            Connection connection,
            long userId,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available
    ) throws SQLException {

        String sql = """
                INSERT INTO translators (
                    user_id, last_name, first_name,
                    middle_name, phone, experience_years,
                    pages_per_day, is_available
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, userId);
            statement.setString(2, lastName);
            statement.setString(3, firstName);
            statement.setString(4, middleName);
            statement.setString(5, phone);
            statement.setInt(6, experienceYears);
            statement.setBigDecimal(7, pagesPerDay);
            statement.setBoolean(8, available);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }

                throw new SQLException(
                        "Не удалось получить ID переводчика"
                );
            }
        }
    }

    private void saveLanguagePairs(
            Connection connection,
            long translatorId,
            List<LanguagePair> languagePairs
    ) throws SQLException {

        String sql = """
                INSERT INTO translator_language_pairs (
                    translator_id,
                    source_language_id,
                    target_language_id
                )
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (LanguagePair pair : languagePairs) {

                statement.setLong(1, translatorId);
                statement.setLong(2, pair.sourceLanguageId());
                statement.setLong(3, pair.targetLanguageId());

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    private void saveSpecializations(
            Connection connection,
            long translatorId,
            List<Long> specializationIds
    ) throws SQLException {

        String sql = """
                INSERT INTO translator_specializations (
                    translator_id, specialization_id
                )
                VALUES (?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (Long specializationId : specializationIds) {

                statement.setLong(1, translatorId);
                statement.setLong(2, specializationId);

                statement.addBatch();
            }

            statement.executeBatch();
        }
    }

    @Override
    public boolean update(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            int experienceYears,
            BigDecimal pagesPerDay,
            boolean available,
            List<LanguagePair> languagePairs,
            List<Long> specializationIds
    ) {

        String sql = """
                UPDATE translators
                SET last_name = ?,
                    first_name = ?,
                    middle_name = ?,
                    phone = ?,
                    experience_years = ?,
                    pages_per_day = ?,
                    is_available = ?
                WHERE id = ?
                """;

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setString(1, lastName);
                    statement.setString(2, firstName);
                    statement.setString(3, middleName);
                    statement.setString(4, phone);
                    statement.setInt(5, experienceYears);
                    statement.setBigDecimal(6, pagesPerDay);
                    statement.setBoolean(7, available);
                    statement.setLong(8, id);

                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                deleteLanguagePairs(connection, id);
                deleteSpecializations(connection, id);

                saveLanguagePairs(connection, id, languagePairs);

                saveSpecializations(
                        connection,
                        id,
                        specializationIds
                );

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка обновления переводчика",
                    exception
            );
        }
    }

    private void deleteLanguagePairs(
            Connection connection,
            long translatorId
    ) throws SQLException {

        String sql = """
                DELETE FROM translator_language_pairs
                WHERE translator_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);
            statement.executeUpdate();
        }
    }

    private void deleteSpecializations(
            Connection connection,
            long translatorId
    ) throws SQLException {

        String sql = """
                DELETE FROM translator_specializations
                WHERE translator_id = ?
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);
            statement.executeUpdate();
        }
    }

    @Override
    public boolean updateActiveStatus(long id, boolean active) {

        String sql = """
                UPDATE users
                SET is_active = ?
                WHERE id = (
                    SELECT user_id
                    FROM translators
                    WHERE id = ?
                )
                AND role = 'TRANSLATOR'
                """;

        return updateBooleanField(sql, id, active);
    }

    @Override
    public boolean updatePersonalData(
            long id,
            String lastName,
            String firstName,
            String middleName,
            String phone
    ) {

        String sql = """
            UPDATE translators
            SET last_name = ?,
                first_name = ?,
                middle_name = ?,
                phone = ?
            WHERE id = ?
              AND EXISTS (
                  SELECT 1
                  FROM users u
                  WHERE u.id = translators.user_id
                    AND u.role = 'TRANSLATOR'
                    AND u.is_active = TRUE
              )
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
            statement.setLong(5, id);

            return statement.executeUpdate() == 1;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка обновления личных данных переводчика",
                    exception
            );
        }
    }

    @Override
    public boolean updateAvailability(long id, boolean available) {

        String sql = """
                UPDATE translators
                SET is_available = ?
                WHERE id = ?
                """;

        return updateBooleanField(sql, id, available);
    }

    private boolean updateBooleanField(
            String sql,
            long id,
            boolean value
    ) {

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setBoolean(1, value);
            statement.setLong(2, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Ошибка изменения статуса переводчика",
                    exception
            );
        }
    }

    private List<LanguagePair> findLanguagePairs(
            Connection connection,
            long translatorId
    ) throws SQLException {

        String sql = """
                SELECT p.source_language_id,
                       p.target_language_id,
                       sl.name AS source_name,
                       tl.name AS target_name
                FROM translator_language_pairs p
                JOIN languages sl ON sl.id = p.source_language_id
                JOIN languages tl ON tl.id = p.target_language_id
                WHERE p.translator_id = ?
                ORDER BY sl.name, tl.name
                """;

        List<LanguagePair> pairs = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    pairs.add(new LanguagePair(
                            resultSet.getLong("source_language_id"),
                            resultSet.getString("source_name"),
                            resultSet.getLong("target_language_id"),
                            resultSet.getString("target_name")
                    ));
                }
            }
        }

        return pairs;
    }

    private List<Specialization> findSpecializations(
            Connection connection,
            long translatorId
    ) throws SQLException {

        String sql = """
                SELECT s.id, s.name, s.description, s.is_active
                FROM translator_specializations ts
                JOIN specializations s
                    ON s.id = ts.specialization_id
                WHERE ts.translator_id = ?
                ORDER BY s.name
                """;

        List<Specialization> specializations = new ArrayList<>();

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    specializations.add(new Specialization(
                            resultSet.getLong("id"),
                            resultSet.getString("name"),
                            resultSet.getString("description"),
                            resultSet.getBoolean("is_active")
                    ));
                }
            }
        }

        return specializations;
    }

    private Translator mapTranslator(
            Connection connection,
            ResultSet resultSet
    ) throws SQLException {

        long id = resultSet.getLong("id");

        return new Translator(
                id,
                resultSet.getLong("user_id"),
                resultSet.getString("last_name"),
                resultSet.getString("first_name"),
                resultSet.getString("middle_name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getInt("experience_years"),
                resultSet.getBigDecimal("pages_per_day"),
                resultSet.getBoolean("is_available"),
                resultSet.getBoolean("is_active"),
                resultSet.getObject(
                        "created_at",
                        OffsetDateTime.class
                ),
                findLanguagePairs(connection, id),
                findSpecializations(connection, id)
        );
    }
}