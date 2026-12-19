package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.Tariff;

import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcTariffRepository implements TariffRepository {

    private final DatabaseConnection databaseConnection;

    private static final String SELECT_TARIFFS = """
            SELECT
                t.id,
                t.source_language_id,
                sl.name AS source_language_name,
                t.target_language_id,
                tl.name AS target_language_name,
                t.specialization_id,
                s.name AS specialization_name,
                t.price_per_page,
                t.urgency_multiplier,
                t.minimum_price,
                t.is_active,
                t.created_at
            FROM tariffs t
            JOIN languages sl ON sl.id = t.source_language_id
            JOIN languages tl ON tl.id = t.target_language_id
            JOIN specializations s ON s.id = t.specialization_id
            WHERE 1 = 1
            """;

    public JdbcTariffRepository(DatabaseConnection databaseConnection) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public List<Tariff> findAll(
            Long sourceLanguageId,
            Long targetLanguageId,
            Long specializationId,
            Boolean active
    ) {
        StringBuilder sql = new StringBuilder(SELECT_TARIFFS);
        List<Object> parameters = new ArrayList<>();

        if (sourceLanguageId != null) {
            sql.append(" AND t.source_language_id = ?");
            parameters.add(sourceLanguageId);
        }

        if (targetLanguageId != null) {
            sql.append(" AND t.target_language_id = ?");
            parameters.add(targetLanguageId);
        }

        if (specializationId != null) {
            sql.append(" AND t.specialization_id = ?");
            parameters.add(specializationId);
        }

        if (active != null) {
            sql.append(" AND t.is_active = ?");
            parameters.add(active);
        }

        sql.append(" ORDER BY sl.name, tl.name, s.name");

        List<Tariff> tariffs = new ArrayList<>();

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    tariffs.add(mapTariff(resultSet));
                }
            }

            return tariffs;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка получения списка тарифов", e);
        }
    }

    @Override
    public Optional<Tariff> findById(long id) {

        String sql = SELECT_TARIFFS + " AND t.id = ?";

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTariff(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка поиска тарифа", e);
        }
    }

    @Override
    public Optional<Tariff> findActiveTariff(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    ) {

        String sql = SELECT_TARIFFS + """
                 AND t.source_language_id = ?
                 AND t.target_language_id = ?
                 AND t.specialization_id = ?
                 AND t.is_active = TRUE
                 AND sl.is_active = TRUE
                 AND tl.is_active = TRUE
                 AND s.is_active = TRUE
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, sourceLanguageId);
            statement.setLong(2, targetLanguageId);
            statement.setLong(3, specializationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTariff(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка поиска действующего тарифа", e);
        }
    }

    @Override
    public boolean exists(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId
    ) {

        String sql = """
                SELECT 1
                FROM tariffs
                WHERE source_language_id = ?
                  AND target_language_id = ?
                  AND specialization_id = ?
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, sourceLanguageId);
            statement.setLong(2, targetLanguageId);
            statement.setLong(3, specializationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка проверки существования тарифа", e);
        }
    }

    @Override
    public long create(
            long sourceLanguageId,
            long targetLanguageId,
            long specializationId,
            BigDecimal pricePerPage,
            BigDecimal urgencyMultiplier,
            BigDecimal minimumPrice,
            boolean active
    ) {

        String sql = """
                INSERT INTO tariffs (
                    source_language_id,
                    target_language_id,
                    specialization_id,
                    price_per_page,
                    urgency_multiplier,
                    minimum_price,
                    is_active
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, sourceLanguageId);
            statement.setLong(2, targetLanguageId);
            statement.setLong(3, specializationId);
            statement.setBigDecimal(4, pricePerPage);
            statement.setBigDecimal(5, urgencyMultiplier);
            statement.setBigDecimal(6, minimumPrice);
            statement.setBoolean(7, active);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }

                throw new IllegalStateException(
                        "Не удалось получить идентификатор тарифа");
            }

        } catch (SQLException e) {

            if ("23505".equals(e.getSQLState())) {
                throw new IllegalArgumentException(
                        "Тариф с такими параметрами уже существует", e);
            }

            throw new IllegalStateException(
                    "Ошибка создания тарифа", e);
        }
    }

    @Override
    public boolean update(
            long id,
            BigDecimal pricePerPage,
            BigDecimal urgencyMultiplier,
            BigDecimal minimumPrice
    ) {

        String sql = """
                UPDATE tariffs
                SET price_per_page = ?,
                    urgency_multiplier = ?,
                    minimum_price = ?
                WHERE id = ?
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, pricePerPage);
            statement.setBigDecimal(2, urgencyMultiplier);
            statement.setBigDecimal(3, minimumPrice);
            statement.setLong(4, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка обновления тарифа", e);
        }
    }

    @Override
    public boolean updateActiveStatus(long id, boolean active) {

        String sql = """
                UPDATE tariffs
                SET is_active = ?
                WHERE id = ?
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setLong(2, id);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка изменения статуса тарифа", e);
        }
    }

    private Tariff mapTariff(ResultSet resultSet) throws SQLException {

        return new Tariff(
                resultSet.getLong("id"),
                resultSet.getLong("source_language_id"),
                resultSet.getString("source_language_name"),
                resultSet.getLong("target_language_id"),
                resultSet.getString("target_language_name"),
                resultSet.getLong("specialization_id"),
                resultSet.getString("specialization_name"),
                resultSet.getBigDecimal("price_per_page"),
                resultSet.getBigDecimal("urgency_multiplier"),
                resultSet.getBigDecimal("minimum_price"),
                resultSet.getBoolean("is_active"),
                resultSet.getObject("created_at", OffsetDateTime.class)
        );
    }
}
