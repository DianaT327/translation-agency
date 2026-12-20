package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.AnalyticsOrder;
import translationagency.model.AnalyticsPayment;
import translationagency.model.AnalyticsPeriod;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AnalyticsRepository {

    private final DatabaseConnection databaseConnection;

    public AnalyticsRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public List<AnalyticsOrder> findOrders(
            AnalyticsPeriod period
    ) {

        StringBuilder sql = new StringBuilder("""
                SELECT o.status,
                       sl.name AS source_language_name,
                       tl.name AS target_language_name,
                       s.name AS specialization_name
                FROM orders o
                JOIN languages sl
                    ON sl.id = o.source_language_id
                JOIN languages tl
                    ON tl.id = o.target_language_id
                JOIN specializations s
                    ON s.id = o.specialization_id
                WHERE 1 = 1
                """);

        appendPeriodFilter(sql, "o.created_at", period);

        sql.append(" ORDER BY o.created_at, o.id");

        List<AnalyticsOrder> orders = new ArrayList<>();

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql.toString())
        ) {

            bindPeriod(statement, period);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    orders.add(new AnalyticsOrder(
                            resultSet.getString("status"),
                            resultSet.getString("source_language_name"),
                            resultSet.getString("target_language_name"),
                            resultSet.getString("specialization_name")
                    ));
                }
            }

            return orders;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка получения заказов для аналитики",
                    exception
            );
        }
    }

    public List<AnalyticsPayment> findPayments(
            AnalyticsPeriod period
    ) {

        StringBuilder sql = new StringBuilder("""
                SELECT p.amount,
                       (p.paid_at AT TIME ZONE 'Europe/Moscow')::date
                           AS paid_date
                FROM payments p
                WHERE 1 = 1
                """);

        appendPeriodFilter(sql, "p.paid_at", period);

        sql.append(" ORDER BY p.paid_at, p.id");

        List<AnalyticsPayment> payments = new ArrayList<>();

        try (
                Connection connection =
                        databaseConnection.getConnection();

                PreparedStatement statement =
                        connection.prepareStatement(sql.toString())
        ) {

            bindPeriod(statement, period);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    payments.add(new AnalyticsPayment(
                            resultSet.getBigDecimal("amount"),
                            resultSet.getDate("paid_date")
                                    .toLocalDate()
                                    .toString()
                    ));
                }
            }

            return payments;

        } catch (SQLException exception) {

            throw new IllegalStateException(
                    "Ошибка получения платежей для аналитики",
                    exception
            );
        }
    }

    private void appendPeriodFilter(
            StringBuilder sql,
            String column,
            AnalyticsPeriod period
    ) {

        if (period.startDate() != null) {

            sql.append(" AND ")
                    .append(column)
                    .append("""
                             >= (CAST(? AS date)::timestamp
                                 AT TIME ZONE 'Europe/Moscow')
                            """);
        }

        if (period.endDate() != null) {

            sql.append(" AND ")
                    .append(column)
                    .append("""
                             < ((CAST(? AS date) + 1)::timestamp
                                AT TIME ZONE 'Europe/Moscow')
                            """);
        }
    }

    private void bindPeriod(
            PreparedStatement statement,
            AnalyticsPeriod period
    ) throws SQLException {

        int parameterIndex = 1;

        if (period.startDate() != null) {

            statement.setObject(
                    parameterIndex++,
                    period.startDate()
            );
        }

        if (period.endDate() != null) {

            statement.setObject(
                    parameterIndex,
                    period.endDate()
            );
        }
    }
}