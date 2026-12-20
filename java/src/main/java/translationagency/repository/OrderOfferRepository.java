package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;

@Repository
public class OrderOfferRepository {

    private final DatabaseConnection databaseConnection;

    public OrderOfferRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public java.util.Map<String, Object> findPendingOffer(long orderId) {

        String sql = """
            SELECT CONCAT_WS(' ', t.last_name,
                       t.first_name, t.middle_name) AS translator_name,
                   f.offered_reward,
                   f.created_at
            FROM order_offers f
            JOIN translators t ON t.id = f.translator_id
            WHERE f.order_id = ?
              AND f.status = 'PENDING'
            """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    return java.util.Map.of(
                            "translatorName",
                            result.getString("translator_name"),
                            "reward",
                            result.getBigDecimal("offered_reward"),
                            "createdAt",
                            result.getObject(
                                    "created_at",
                                    java.time.OffsetDateTime.class
                            ).atZoneSameInstant(
                                    java.time.ZoneId.of("Europe/Moscow")
                            )
                    );
                }

                return null;
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Не удалось получить отправленное предложение",
                    e
            );
        }
    }

    public boolean createOffer(
            long orderId,
            long translatorId,
            long managerId,
            BigDecimal reward
    ) {

        String updateOrderSql = """
                UPDATE orders o
                SET manager_id = ?,
                    status = 'AWAITING_TRANSLATOR',
                    updated_at = CURRENT_TIMESTAMP
                WHERE o.id = ?
                  AND o.status = 'APPROVED'
                  AND o.total_price >= ?
                  AND ? >= 0
                  AND EXISTS (
                      SELECT 1
                      FROM translators t
                      JOIN users u ON u.id = t.user_id
                      JOIN translator_language_pairs p
                          ON p.translator_id = t.id
                      JOIN translator_specializations s
                          ON s.translator_id = t.id
                      WHERE t.id = ?
                        AND u.is_active = TRUE
                        AND u.role = 'TRANSLATOR'
                        AND t.is_available = TRUE
                        AND p.source_language_id = o.source_language_id
                        AND p.target_language_id = o.target_language_id
                        AND s.specialization_id = o.specialization_id
                  )
                  AND NOT EXISTS (
                      SELECT 1
                      FROM order_offers f
                      WHERE f.order_id = o.id
                        AND f.translator_id = ?
                        AND f.status = 'REJECTED'
                  )
                """;

        String insertOfferSql = """
                INSERT INTO order_offers (
                    order_id,
                    translator_id,
                    manager_id,
                    offered_reward,
                    status
                )
                VALUES (?, ?, ?, ?, 'PENDING')
                """;

        String historySql = """
                INSERT INTO order_status_history (
                    order_id,
                    old_status,
                    new_status,
                    changed_by,
                    comment
                )
                VALUES (
                    ?,
                    'APPROVED',
                    'AWAITING_TRANSLATOR',
                    ?,
                    ?
                )
                """;

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     updateOrderSql
                             )) {

                    statement.setLong(1, managerId);
                    statement.setLong(2, orderId);
                    statement.setBigDecimal(3, reward);
                    statement.setBigDecimal(4, reward);
                    statement.setLong(5, translatorId);
                    statement.setLong(6, translatorId);

                    if (statement.executeUpdate() != 1) {

                        connection.rollback();

                        return false;
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     insertOfferSql
                             )) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, translatorId);
                    statement.setLong(3, managerId);
                    statement.setBigDecimal(4, reward);

                    statement.executeUpdate();
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     historySql
                             )) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, managerId);

                    statement.setString(
                            3,
                            "Менеджер отправил предложение переводчику"
                    );

                    statement.executeUpdate();
                }

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Не удалось отправить предложение переводчику",
                    e
            );
        }
    }
}