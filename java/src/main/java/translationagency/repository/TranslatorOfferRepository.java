package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.OrderOffer;

import java.sql.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Repository
public class TranslatorOfferRepository {

    private final DatabaseConnection databaseConnection;

    public TranslatorOfferRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public List<OrderOffer> findByEmail(String email) {

        String sql = """
                SELECT f.id,
                       f.order_id,
                       o.title AS order_title,
                       sl.name AS source_language_name,
                       tl.name AS target_language_name,
                       s.name AS specialization_name,
                       o.page_count,
                       o.agreed_deadline,
                       f.offered_reward,
                       f.status,
                       f.created_at
                FROM order_offers f
                JOIN orders o ON o.id = f.order_id
                JOIN translators t ON t.id = f.translator_id
                JOIN users u ON u.id = t.user_id
                JOIN languages sl ON sl.id = o.source_language_id
                JOIN languages tl ON tl.id = o.target_language_id
                JOIN specializations s ON s.id = o.specialization_id
                WHERE LOWER(u.email) = LOWER(?)
                  AND u.is_active = TRUE
                  AND u.role = 'TRANSLATOR'
                ORDER BY
                    CASE WHEN f.status = 'PENDING'
                         THEN 0 ELSE 1 END,
                    f.created_at DESC,
                    f.id DESC
                """;

        List<OrderOffer> offers = new ArrayList<>();

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {

                    offers.add(new OrderOffer(
                            result.getLong("id"),
                            result.getLong("order_id"),
                            result.getString("order_title"),
                            result.getString("source_language_name"),
                            result.getString("target_language_name"),
                            result.getString("specialization_name"),
                            result.getInt("page_count"),
                            result.getObject(
                                    "agreed_deadline",
                                    LocalDate.class
                            ),
                            result.getBigDecimal("offered_reward"),
                            result.getString("status"),
                            result.getObject(
                                    "created_at",
                                    OffsetDateTime.class
                            )
                    ));
                }
            }

            return offers;

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Не удалось получить предложения переводчика",
                    e
            );
        }
    }

    public boolean respondToOffer(
            long offerId,
            String email,
            boolean accepted,
            String comment
    ) {

        String selectSql = """
                SELECT f.order_id,
                       f.translator_id,
                       f.offered_reward,
                       u.id AS user_id
                FROM order_offers f
                JOIN orders o ON o.id = f.order_id
                JOIN translators t ON t.id = f.translator_id
                JOIN users u ON u.id = t.user_id
                WHERE f.id = ?
                  AND LOWER(u.email) = LOWER(?)
                  AND u.role = 'TRANSLATOR'
                  AND u.is_active = TRUE
                  AND f.status = 'PENDING'
                  AND o.status = 'AWAITING_TRANSLATOR'
                FOR UPDATE OF o, f
                """;

        String updateOfferSql = """
                UPDATE order_offers
                SET status = ?,
                    response_comment = ?,
                    responded_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'PENDING'
                """;

        String updateOrderSql = """
                UPDATE orders
                SET translator_id = ?,
                    translator_reward = ?,
                    status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'AWAITING_TRANSLATOR'
                """;

        String historySql = """
                INSERT INTO order_status_history (
                    order_id,
                    old_status,
                    new_status,
                    changed_by,
                    comment
                )
                VALUES (?, 'AWAITING_TRANSLATOR', ?, ?, ?)
                """;

        String offerStatus = accepted
                ? "ACCEPTED"
                : "REJECTED";

        String orderStatus = accepted
                ? "IN_PROGRESS"
                : "APPROVED";

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                long orderId;
                long translatorId;
                long userId;
                BigDecimal reward;

                try (PreparedStatement statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setLong(1, offerId);
                    statement.setString(2, email);

                    try (ResultSet result =
                                 statement.executeQuery()) {

                        if (!result.next()) {

                            connection.rollback();
                            return false;
                        }

                        orderId = result.getLong("order_id");

                        translatorId =
                                result.getLong("translator_id");

                        userId = result.getLong("user_id");

                        reward =
                                result.getBigDecimal("offered_reward");
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     updateOfferSql
                             )) {

                    statement.setString(1, offerStatus);
                    statement.setString(2, comment);
                    statement.setLong(3, offerId);

                    if (statement.executeUpdate() != 1) {

                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     updateOrderSql
                             )) {

                    if (accepted) {

                        statement.setLong(1, translatorId);
                        statement.setBigDecimal(2, reward);

                    } else {

                        statement.setNull(1, Types.BIGINT);
                        statement.setNull(2, Types.NUMERIC);
                    }

                    statement.setString(3, orderStatus);
                    statement.setLong(4, orderId);

                    if (statement.executeUpdate() != 1) {

                        connection.rollback();
                        return false;
                    }
                }

                try (PreparedStatement statement =
                             connection.prepareStatement(
                                     historySql
                             )) {

                    statement.setLong(1, orderId);
                    statement.setString(2, orderStatus);
                    statement.setLong(3, userId);

                    String historyComment = accepted
                            ? "Переводчик принял предложение"
                            : "Переводчик отклонил предложение";

                    if (comment != null && !comment.isBlank()) {

                        historyComment += ": " + comment;
                    }

                    statement.setString(4, historyComment);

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
                    "Не удалось сохранить ответ переводчика",
                    e
            );
        }
    }
}