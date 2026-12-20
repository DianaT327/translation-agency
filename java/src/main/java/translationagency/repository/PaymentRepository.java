package translationagency.repository;

import org.springframework.stereotype.Repository;

import translationagency.config.DatabaseConnection;
import translationagency.model.Payment;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Connection;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PaymentRepository {

    private final DatabaseConnection databaseConnection;

    public PaymentRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public boolean payOrder(
            long orderId,
            long clientId,
            long userId
    ) {

        String selectSql = """
                SELECT total_price
                FROM orders
                WHERE id = ?
                  AND client_id = ?
                  AND status = 'AWAITING_PAYMENT'
                  AND total_price > 0
                FOR UPDATE
                """;

        String paymentSql = """
                INSERT INTO payments (
                    order_id,
                    client_id,
                    amount,
                    payment_method
                )
                VALUES (?, ?, ?, 'SIMULATED')
                """;

        String updateSql = """
                UPDATE orders
                SET status = 'READY_FOR_DOWNLOAD',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;

        try (var connection = databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                BigDecimal amount;

                try (var statement =
                             connection.prepareStatement(selectSql)) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, clientId);

                    try (var result = statement.executeQuery()) {

                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }

                        amount = result.getBigDecimal("total_price");
                    }
                }

                try (var statement =
                             connection.prepareStatement(paymentSql)) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, clientId);
                    statement.setBigDecimal(3, amount);

                    statement.executeUpdate();
                }

                try (var statement =
                             connection.prepareStatement(updateSql)) {

                    statement.setLong(1, orderId);
                    statement.executeUpdate();
                }

                insertHistory(
                        connection,
                        orderId,
                        "AWAITING_PAYMENT",
                        "READY_FOR_DOWNLOAD",
                        userId,
                        "Клиент выполнил имитационную оплату"
                );

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось зарегистрировать оплату",
                    exception
            );
        }
    }

    public Optional<Payment> findByOrderId(long orderId) {

        String sql = """
                SELECT id,
                       order_id,
                       client_id,
                       amount,
                       transaction_number,
                       payment_method,
                       paid_at
                FROM payments
                WHERE order_id = ?
                """;

        try (var connection = databaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);

            try (var result = statement.executeQuery()) {

                if (!result.next()) {
                    return Optional.empty();
                }

                Payment payment = new Payment(
                        result.getLong("id"),
                        result.getLong("order_id"),
                        result.getLong("client_id"),
                        result.getBigDecimal("amount"),
                        result.getObject(
                                "transaction_number",
                                UUID.class
                        ),
                        result.getString("payment_method"),
                        result.getObject(
                                "paid_at",
                                OffsetDateTime.class
                        )
                );

                return Optional.of(payment);
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось получить информацию об оплате",
                    exception
            );
        }
    }

    public boolean completeOrder(
            long orderId,
            long clientId,
            long userId
    ) {

        String sql = """
                UPDATE orders
                SET status = 'COMPLETED',
                    completed_at = CURRENT_TIMESTAMP,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND client_id = ?
                  AND status = 'READY_FOR_DOWNLOAD'
                  AND EXISTS (
                      SELECT 1
                      FROM payments
                      WHERE order_id = orders.id
                        AND client_id = orders.client_id
                        AND amount = orders.total_price
                  )
                  AND EXISTS (
                      SELECT 1
                      FROM order_documents
                      WHERE order_id = orders.id
                        AND document_type = 'TRANSLATION'
                  )
                """;

        try (var connection = databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                try (var statement =
                             connection.prepareStatement(sql)) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, clientId);

                    if (statement.executeUpdate() == 0) {
                        connection.rollback();
                        return false;
                    }
                }

                insertHistory(
                        connection,
                        orderId,
                        "READY_FOR_DOWNLOAD",
                        "COMPLETED",
                        userId,
                        "Клиент подтвердил получение перевода"
                );

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось завершить заказ",
                    exception
            );
        }
    }

    private void insertHistory(
            Connection connection,
            long orderId,
            String oldStatus,
            String newStatus,
            long userId,
            String comment
    ) throws SQLException {

        String sql = """
                INSERT INTO order_status_history (
                    order_id,
                    old_status,
                    new_status,
                    changed_by,
                    comment
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (var statement = connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);
            statement.setString(2, oldStatus);
            statement.setString(3, newStatus);
            statement.setLong(4, userId);
            statement.setString(5, comment);

            statement.executeUpdate();
        }
    }
}