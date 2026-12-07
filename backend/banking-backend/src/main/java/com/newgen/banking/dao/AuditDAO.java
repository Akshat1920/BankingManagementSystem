
package com.newgen.banking.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class AuditDAO {

    public void save(
            Connection connection,
            String transactionId,
            String operation,
            String result,
            long durationMs,
            String details) throws SQLException {

        String sql = """
                INSERT INTO transaction_audit
                (transaction_id, event_timestamp, thread_name,
                 operation, result, duration_ms, details)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, transactionId);

            statement.setTimestamp(
                    2, Timestamp.valueOf(LocalDateTime.now())
            );

            statement.setString(
                    3, Thread.currentThread().getName()
            );

            statement.setString(4, operation);
            statement.setString(5, result);
            statement.setLong(6, durationMs);
            statement.setString(7, details);

            statement.executeUpdate();
        }
    }
}
