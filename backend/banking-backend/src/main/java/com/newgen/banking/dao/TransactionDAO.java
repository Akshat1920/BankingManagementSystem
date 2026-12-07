
package com.newgen.banking.dao;

import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class TransactionDAO {

    public void save(Transaction transaction) throws SQLException {

        try (Connection connection = DBConnection.getConnection()) {
            save(connection, transaction);
        }
    }

    public void save(
            Connection connection,
            Transaction transaction) throws SQLException {

        String sql = """
                INSERT INTO bank_transaction
                (transaction_id, transaction_type, amount,
                 source_account_id, destination_account_id,
                 transaction_status, description)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transaction.getTransactionId());
            statement.setString(2, transaction.getTransactionType());
            statement.setBigDecimal(3, transaction.getAmount());
            statement.setString(4, transaction.getSourceAccountId());
            statement.setString(5, transaction.getDestinationAccountId());
            statement.setString(6, transaction.getTransactionStatus());
            statement.setString(7, transaction.getDescription());

            statement.executeUpdate();
        }
    }

    public Transaction findByTransactionId(String transactionId)
            throws SQLException {

        String sql = """
                SELECT * FROM bank_transaction
                WHERE transaction_id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transactionId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    Timestamp timestamp = resultSet.getTimestamp("created_at");

                    return new Transaction(
                            resultSet.getString("transaction_id"),
                            resultSet.getString("transaction_type"),
                            resultSet.getBigDecimal("amount"),
                            resultSet.getString("source_account_id"),
                            resultSet.getString("destination_account_id"),
                            resultSet.getString("transaction_status"),
                            resultSet.getString("description"),
                            timestamp.toLocalDateTime());
                }
            }
        }

        return null;
    }

    public Transaction findByTransactionId(
            Connection connection,
            String transactionId) throws SQLException {

        String sql = """
                SELECT * FROM bank_transaction
                WHERE transaction_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, transactionId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    Timestamp timestamp = resultSet.getTimestamp("created_at");

                    return new Transaction(
                            resultSet.getString("transaction_id"),
                            resultSet.getString("transaction_type"),
                            resultSet.getBigDecimal("amount"),
                            resultSet.getString("source_account_id"),
                            resultSet.getString("destination_account_id"),
                            resultSet.getString("transaction_status"),
                            resultSet.getString("description"),
                            timestamp.toLocalDateTime());
                }
            }
        }

        return null;
    }
}
