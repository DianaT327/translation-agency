package translationagency.repository;

import org.springframework.stereotype.Repository;
import translationagency.config.DatabaseConnection;
import translationagency.model.OrderStatus;
import translationagency.model.StoredDocument;

import java.sql.*;
import java.util.Optional;

@Repository
public class TranslatorWorkRepository {

    private final DatabaseConnection databaseConnection;

    public TranslatorWorkRepository(
            DatabaseConnection databaseConnection
    ) {
        this.databaseConnection = databaseConnection;
    }

    public Optional<Long> findTranslatorIdByEmail(String email) {

        String sql = """
                SELECT t.id
                FROM translators t
                JOIN users u ON u.id = t.user_id
                WHERE LOWER(u.email) = LOWER(?)
                  AND u.role = 'TRANSLATOR'
                  AND u.is_active = TRUE
                """;

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(result.getLong("id"));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {

            throw new IllegalStateException(
                    "Не удалось получить данные переводчика",
                    e
            );
        }
    }
    public boolean submitTranslation(
            long orderId,
            long translatorId,
            long userId,
            StoredDocument document
    ) {

        String lockSql = """
            SELECT status
            FROM orders
            WHERE id = ?
              AND translator_id = ?
              AND status IN ('IN_PROGRESS', 'REVISION_REQUIRED')
            FOR UPDATE
            """;

        String versionSql = """
            SELECT COALESCE(MAX(version_number), 0) + 1
            FROM order_documents
            WHERE order_id = ?
              AND document_type = 'TRANSLATION'
            """;

        String documentSql = """
            INSERT INTO order_documents (
                order_id,
                uploaded_by,
                document_type,
                original_name,
                stored_name,
                file_path,
                content_type,
                file_size,
                version_number
            )
            VALUES (?, ?, 'TRANSLATION', ?, ?, ?, ?, ?, ?)
            """;

        String updateSql = """
            UPDATE orders
            SET status = 'UNDER_REVIEW',
                review_comment = NULL,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
            """;

        String historySql = """
            INSERT INTO order_status_history (
                order_id,
                old_status,
                new_status,
                changed_by,
                comment
            )
            VALUES (?, ?, 'UNDER_REVIEW', ?, ?)
            """;

        try (var connection = databaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                OrderStatus oldStatus;

                try (var statement = connection.prepareStatement(lockSql)) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, translatorId);

                    try (var result = statement.executeQuery()) {

                        if (!result.next()) {
                            connection.rollback();
                            return false;
                        }

                        oldStatus = OrderStatus.valueOf(
                                result.getString("status")
                        );
                    }
                }

                int versionNumber;

                try (var statement = connection.prepareStatement(versionSql)) {

                    statement.setLong(1, orderId);

                    try (var result = statement.executeQuery()) {
                        result.next();
                        versionNumber = result.getInt(1);
                    }
                }

                try (var statement = connection.prepareStatement(documentSql)) {

                    statement.setLong(1, orderId);
                    statement.setLong(2, userId);
                    statement.setString(3, document.originalName());
                    statement.setString(4, document.storedName());
                    statement.setString(5, document.filePath());
                    statement.setString(6, document.contentType());
                    statement.setLong(7, document.fileSize());
                    statement.setInt(8, versionNumber);

                    statement.executeUpdate();
                }

                try (var statement = connection.prepareStatement(updateSql)) {

                    statement.setLong(1, orderId);
                    statement.executeUpdate();
                }

                try (var statement = connection.prepareStatement(historySql)) {

                    statement.setLong(1, orderId);
                    statement.setString(2, oldStatus.name());
                    statement.setLong(3, userId);

                    statement.setString(
                            4,
                            "Перевод отправлен на проверку. Версия "
                                    + versionNumber
                    );

                    statement.executeUpdate();
                }

                connection.commit();

                return true;

            } catch (java.sql.SQLException | RuntimeException exception) {

                connection.rollback();
                throw exception;
            }

        } catch (java.sql.SQLException exception) {

            throw new IllegalStateException(
                    "Не удалось зарегистрировать результат перевода",
                    exception
            );
        }
    }
}