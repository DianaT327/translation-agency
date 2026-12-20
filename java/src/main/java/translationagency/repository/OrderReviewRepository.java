package translationagency.repository;

import org.springframework.stereotype.Repository;

import translationagency.config.DatabaseConnection;
import translationagency.model.OrderStatus;

import java.sql.SQLException;

@Repository
public class OrderReviewRepository {

    private final DatabaseConnection databaseConnection;

    public OrderReviewRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public boolean reviewTranslation(
            long orderId,
            long managerId,
            boolean approved,
            String comment
    ) {

        OrderStatus newStatus = approved
                ? OrderStatus.AWAITING_PAYMENT
                : OrderStatus.REVISION_REQUIRED;

        String updateSql = """
                UPDATE orders
                SET status = ?,
                    manager_id = ?,
                    review_comment = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'UNDER_REVIEW'
                  AND EXISTS (
                      SELECT 1
                      FROM order_documents
                      WHERE order_id = orders.id
                        AND document_type = 'TRANSLATION'
                  )
                  AND EXISTS (
                      SELECT 1
                      FROM users
                      WHERE id = ?
                        AND role = 'MANAGER'
                        AND is_active = TRUE
                  )
                """;

        String historySql = """
                INSERT INTO order_status_history (
                    order_id,
                    old_status,
                    new_status,
                    changed_by,
                    comment
                )
                VALUES (?, 'UNDER_REVIEW', ?, ?, ?)
                """;

        try (var connection = databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (var statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setString(1, newStatus.name());
                    statement.setLong(2, managerId);
                    statement.setString(3, approved ? null : comment);
                    statement.setLong(4, orderId);
                    statement.setLong(5, managerId);

                    int updatedRows = statement.executeUpdate();

                    if (updatedRows == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                String historyComment = approved
                        ? "Перевод одобрен менеджером"
                        : "Перевод возвращён на доработку: " + comment;

                try (var statement =
                             connection.prepareStatement(historySql)) {

                    statement.setLong(1, orderId);
                    statement.setString(2, newStatus.name());
                    statement.setLong(3, managerId);
                    statement.setString(4, historyComment);

                    statement.executeUpdate();
                }

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось сохранить результат проверки перевода",
                    exception
            );
        }
    }
}