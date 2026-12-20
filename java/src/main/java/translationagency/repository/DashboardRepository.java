package translationagency.repository;

import org.springframework.stereotype.Repository;

import translationagency.config.DatabaseConnection;
import translationagency.model.ManagerDashboard;
import translationagency.model.ClientDashboard;
import translationagency.model.TranslatorDashboard;

import java.sql.SQLException;

@Repository
public class DashboardRepository {

    private final DatabaseConnection databaseConnection;

    public DashboardRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public ManagerDashboard getManagerDashboard() {

        String sql = """
                SELECT
                    COUNT(*) AS total_orders,

                    COUNT(*) FILTER (
                        WHERE status NOT IN ('COMPLETED', 'CANCELLED')
                    ) AS active_orders,

                    COUNT(*) FILTER (
                        WHERE status = 'COMPLETED'
                    ) AS completed_orders,

                    (
                        SELECT COALESCE(SUM(amount), 0)
                        FROM payments
                    ) AS total_revenue

                FROM orders
                """;

        try (var connection = databaseConnection.getConnection();
             var statement = connection.prepareStatement(sql);
             var result = statement.executeQuery()) {

            result.next();

            return new ManagerDashboard(
                    result.getLong("total_orders"),
                    result.getLong("active_orders"),
                    result.getLong("completed_orders"),
                    result.getBigDecimal("total_revenue")
            );

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось получить статистику менеджера",
                    exception
            );
        }
    }

    public ClientDashboard getClientDashboard(long clientId) {

        String sql = """
                SELECT
                    COUNT(*) AS total_orders,

                    COUNT(*) FILTER (
                        WHERE status NOT IN ('COMPLETED', 'CANCELLED')
                    ) AS active_orders,

                    COUNT(*) FILTER (
                        WHERE status = 'COMPLETED'
                    ) AS completed_orders,

                    COUNT(*) FILTER (
                        WHERE status = 'AWAITING_PAYMENT'
                    ) AS awaiting_payment

                FROM orders
                WHERE client_id = ?
                """;

        try (var connection = databaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {

            statement.setLong(1, clientId);

            try (var result = statement.executeQuery()) {

                result.next();

                return new ClientDashboard(
                        result.getLong("total_orders"),
                        result.getLong("active_orders"),
                        result.getLong("completed_orders"),
                        result.getLong("awaiting_payment")
                );
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось получить статистику клиента",
                    exception
            );
        }
    }

    public TranslatorDashboard getTranslatorDashboard(
            long translatorId
    ) {

        String sql = """
                SELECT
                    (
                        SELECT COUNT(*)
                        FROM order_offers
                        WHERE translator_id = ?
                          AND status = 'PENDING'
                    ) AS pending_offers,

                    COUNT(*) FILTER (
                        WHERE status NOT IN ('COMPLETED', 'CANCELLED')
                    ) AS active_orders,

                    COUNT(*) FILTER (
                        WHERE status = 'COMPLETED'
                    ) AS completed_orders,

                    COALESCE(
                        SUM(translator_reward) FILTER (
                            WHERE status = 'COMPLETED'
                        ),
                        0
                    ) AS total_reward

                FROM orders
                WHERE translator_id = ?
                """;

        try (var connection = databaseConnection.getConnection();
             var statement = connection.prepareStatement(sql)) {

            statement.setLong(1, translatorId);
            statement.setLong(2, translatorId);

            try (var result = statement.executeQuery()) {

                result.next();

                return new TranslatorDashboard(
                        result.getLong("pending_offers"),
                        result.getLong("active_orders"),
                        result.getLong("completed_orders"),
                        result.getBigDecimal("total_reward")
                );
            }

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось получить статистику переводчика",
                    exception
            );
        }
    }
}