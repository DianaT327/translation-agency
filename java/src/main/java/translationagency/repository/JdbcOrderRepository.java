package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.dto.OrderCreateDto;
import translationagency.model.*;

import java.sql.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

@Repository
public class JdbcOrderRepository implements OrderRepository {

    private final DatabaseConnection databaseConnection;

    private static final String SELECT_ORDER = """
            SELECT o.*,
                   CASE
                       WHEN c.client_type = 'LEGAL_ENTITY'
                       THEN c.organization_name
                       ELSE CONCAT_WS(' ', c.last_name,
                           c.first_name, c.middle_name)
                   END AS client_name,
                   CONCAT_WS(' ', t.last_name,
                       t.first_name, t.middle_name)
                       AS translator_name,
                   sl.name AS source_language_name,
                   tl.name AS target_language_name,
                   s.name AS specialization_name
            FROM orders o
            JOIN clients c ON c.id = o.client_id
            LEFT JOIN translators t ON t.id = o.translator_id
            JOIN languages sl ON sl.id = o.source_language_id
            JOIN languages tl ON tl.id = o.target_language_id
            JOIN specializations s ON s.id = o.specialization_id
            """;

    public JdbcOrderRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    @Override
    public long create(
            long clientId,
            long createdBy,
            Long managerId,
            Long tariffId,
            OrderCreateDto dto,
            String sourceText,
            TextAnalysisResult analysis,
            StoredDocument document
    ) {

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                long orderId = insertOrder(
                        connection, clientId, managerId,
                        tariffId, dto, sourceText, analysis
                );

                if (document != null) {
                    insertSourceDocument(
                            connection, orderId,
                            createdBy, document
                    );
                }

                insertInitialHistory(
                        connection, orderId, createdBy
                );

                connection.commit();

                return orderId;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось создать заказ", e
            );
        }
    }

    private long insertOrder(
            Connection connection,
            long clientId,
            Long managerId,
            Long tariffId,
            OrderCreateDto dto,
            String sourceText,
            TextAnalysisResult analysis
    ) throws SQLException {

        String sql = """
                INSERT INTO orders (
                    client_id, manager_id, title,
                    source_language_id, target_language_id,
                    specialization_id, tariff_id,
                    source_text, client_comment,
                    character_count, word_count, page_count,
                    is_urgent, desired_deadline, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                        ?, ?, ?, ?, 'NEW')
                RETURNING id
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, clientId);
            statement.setObject(2, managerId, Types.BIGINT);
            statement.setString(3, dto.getTitle().trim());
            statement.setLong(4, dto.getSourceLanguageId());
            statement.setLong(5, dto.getTargetLanguageId());
            statement.setLong(6, dto.getSpecializationId());
            statement.setObject(7, tariffId, Types.BIGINT);
            statement.setString(8, sourceText);
            statement.setString(9, dto.getClientComment());
            statement.setInt(10, analysis.characterCount());
            statement.setInt(11, analysis.wordCount());
            statement.setInt(12, analysis.pageCount());
            statement.setBoolean(13, dto.isUrgent());
            statement.setObject(14, dto.getDesiredDeadline());

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return result.getLong("id");
                }

                throw new SQLException(
                        "Не получен идентификатор заказа"
                );
            }
        }
    }

    private void insertSourceDocument(
            Connection connection,
            long orderId,
            long uploadedBy,
            StoredDocument document
    ) throws SQLException {

        String sql = """
                INSERT INTO order_documents (
                    order_id, uploaded_by, document_type,
                    original_name, stored_name, file_path,
                    content_type, file_size, version_number
                )
                VALUES (?, ?, 'SOURCE', ?, ?, ?, ?, ?, 1)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);
            statement.setLong(2, uploadedBy);
            statement.setString(3, document.originalName());
            statement.setString(4, document.storedName());
            statement.setString(5, document.filePath());
            statement.setString(6, document.contentType());
            statement.setLong(7, document.fileSize());

            statement.executeUpdate();
        }
    }

    private void insertInitialHistory(
            Connection connection,
            long orderId,
            long changedBy
    ) throws SQLException {

        insertStatusHistory(
                connection,
                orderId,
                null,
                OrderStatus.NEW,
                changedBy,
                "Заказ создан"
        );
    }

    @Override
    public Optional<Long> findClientIdByEmail(String email) {

        String sql = """
                SELECT c.id
                FROM clients c
                JOIN users u ON u.id = c.user_id
                WHERE LOWER(u.email) = LOWER(?)
                  AND u.is_active = TRUE
                  AND u.role = 'CLIENT'
                """;

        return findIdByEmail(sql, email);
    }

    @Override
    public Optional<Long> findUserIdByEmail(String email) {

        String sql = """
                SELECT id
                FROM users
                WHERE LOWER(email) = LOWER(?)
                  AND is_active = TRUE
                """;

        return findIdByEmail(sql, email);
    }

    private Optional<Long> findIdByEmail(
            String sql, String email
    ) {

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(result.getLong("id"));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить пользователя", e
            );
        }
    }

    @Override
    public List<Order> findAll(
            String search,
            OrderStatus status,
            Long clientId,
            Long translatorId
    ) {

        StringBuilder sql = new StringBuilder(
                SELECT_ORDER + " WHERE 1 = 1"
        );

        List<Object> parameters = new ArrayList<>();

        if (search != null && !search.isBlank()) {

            sql.append("""
                     AND (
                         o.title ILIKE ?
                         OR CAST(o.id AS TEXT) = ?
                     )
                    """);

            parameters.add("%" + search.trim() + "%");
            parameters.add(search.trim());
        }

        if (status != null) {
            sql.append(" AND o.status = ?");
            parameters.add(status.name());
        }

        if (clientId != null) {
            sql.append(" AND o.client_id = ?");
            parameters.add(clientId);
        }

        if (translatorId != null) {
            sql.append(" AND o.translator_id = ?");
            parameters.add(translatorId);
        }

        sql.append(" ORDER BY o.created_at DESC, o.id DESC");

        List<Order> orders = new ArrayList<>();

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    orders.add(mapOrder(result));
                }
            }

            return orders;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить список заказов", e
            );
        }
    }

    @Override
    public Optional<Order> findById(long id) {

        String sql = SELECT_ORDER + " WHERE o.id = ?";

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapOrder(result));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить заказ", e
            );
        }
    }

    @Override
    public List<OrderDocument> findDocumentsByOrderId(
            long orderId
    ) {

        String sql = """
                SELECT *
                FROM order_documents
                WHERE order_id = ?
                ORDER BY document_type, version_number DESC
                """;

        List<OrderDocument> documents = new ArrayList<>();

        try (Connection connection =
                     databaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);

            try (ResultSet result = statement.executeQuery()) {

                while (result.next()) {
                    documents.add(mapDocument(result));
                }
            }

            return documents;

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить документы заказа", e
            );
        }
    }

    private Order mapOrder(ResultSet result)
            throws SQLException {

        return new Order(
                result.getLong("id"),
                result.getLong("client_id"),
                result.getString("client_name"),
                result.getObject("manager_id", Long.class),
                result.getObject("translator_id", Long.class),
                result.getString("translator_name"),
                result.getString("title"),
                result.getLong("source_language_id"),
                result.getString("source_language_name"),
                result.getLong("target_language_id"),
                result.getString("target_language_name"),
                result.getLong("specialization_id"),
                result.getString("specialization_name"),
                result.getObject("tariff_id", Long.class),
                result.getString("source_text"),
                result.getString("client_comment"),
                result.getObject("character_count", Integer.class),
                result.getObject("word_count", Integer.class),
                result.getObject("page_count", Integer.class),
                result.getBoolean("is_urgent"),
                result.getObject("desired_deadline", LocalDate.class),
                result.getObject("agreed_deadline", LocalDate.class),
                result.getBigDecimal("total_price"),
                result.getBigDecimal("translator_reward"),
                OrderStatus.valueOf(result.getString("status")),
                result.getString("review_comment"),
                result.getObject("created_at", OffsetDateTime.class),
                result.getObject("updated_at", OffsetDateTime.class),
                result.getObject("completed_at", OffsetDateTime.class)
        );
    }

    private OrderDocument mapDocument(ResultSet result)
            throws SQLException {

        return new OrderDocument(
                result.getLong("id"),
                result.getLong("order_id"),
                result.getLong("uploaded_by"),
                result.getString("document_type"),
                result.getString("original_name"),
                result.getString("stored_name"),
                result.getString("file_path"),
                result.getString("content_type"),
                result.getLong("file_size"),
                result.getInt("version_number"),
                result.getObject("uploaded_at", OffsetDateTime.class)
        );
    }

    @Override
    public boolean proposeTerms(
            long orderId,
            long managerId,
            Long tariffId,
            BigDecimal totalPrice,
            LocalDate agreedDeadline
    ) {

        String sql = """
            UPDATE orders
            SET manager_id = ?,
                tariff_id = ?,
                total_price = ?,
                agreed_deadline = ?,
                status = 'AWAITING_APPROVAL',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND status = 'NEW'
            """;

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setLong(1, managerId);
                statement.setObject(2, tariffId, Types.BIGINT);
                statement.setBigDecimal(3, totalPrice);
                statement.setObject(4, agreedDeadline);
                statement.setLong(5, orderId);

                if (statement.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }

                insertStatusHistory(
                        connection,
                        orderId,
                        OrderStatus.NEW,
                        OrderStatus.AWAITING_APPROVAL,
                        managerId,
                        "Менеджер предложил стоимость и срок выполнения"
                );

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось сохранить условия заказа", e
            );
        }
    }

    @Override
    public boolean respondToTerms(
            long orderId,
            long clientId,
            long userId,
            boolean accepted
    ) {

        OrderStatus newStatus = accepted
                ? OrderStatus.APPROVED
                : OrderStatus.CANCELLED;

        String comment = accepted
                ? "Клиент согласовал условия заказа"
                : "Клиент отклонил условия заказа";

        String sql = """
            UPDATE orders
            SET status = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND client_id = ?
              AND status = 'AWAITING_APPROVAL'
            """;

        try (Connection connection =
                     databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setString(1, newStatus.name());
                statement.setLong(2, orderId);
                statement.setLong(3, clientId);

                if (statement.executeUpdate() != 1) {
                    connection.rollback();
                    return false;
                }

                insertStatusHistory(
                        connection,
                        orderId,
                        OrderStatus.AWAITING_APPROVAL,
                        newStatus,
                        userId,
                        comment
                );

                connection.commit();

                return true;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось сохранить решение клиента", e
            );
        }
    }

    private void insertStatusHistory(
            Connection connection,
            long orderId,
            OrderStatus oldStatus,
            OrderStatus newStatus,
            long changedBy,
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

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, orderId);
            statement.setString(
                    2,
                    oldStatus == null ? null : oldStatus.name()
            );
            statement.setString(3, newStatus.name());
            statement.setLong(4, changedBy);
            statement.setString(5, comment);

            statement.executeUpdate();
        }
    }
}