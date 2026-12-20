package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

@Repository
public class TranslatorSelectionRepository {

    private final DatabaseConnection databaseConnection;

    public TranslatorSelectionRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public int countActiveOrders(long translatorId) {

        String sql = """
                SELECT COUNT(*)
                FROM orders
                WHERE translator_id = ?
                  AND status IN (
                      'IN_PROGRESS',
                      'UNDER_REVIEW',
                      'REVISION_REQUIRED'
                  )
                """;

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);

            try (ResultSet result = statement.executeQuery()) {

                result.next();

                return result.getInt(1);
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось определить загруженность переводчика",
                    e
            );
        }
    }

    public Set<Long> findRejectedTranslatorIds(long orderId) {

        String sql = """
                SELECT translator_id
                FROM order_offers
                WHERE order_id = ?
                  AND status = 'REJECTED'
                """;

        Set<Long> translatorIds = new HashSet<>();

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    translatorIds.add(
                            result.getLong("translator_id")
                    );
                }
            }

            return translatorIds;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить историю предложений",
                    e
            );
        }
    }
}