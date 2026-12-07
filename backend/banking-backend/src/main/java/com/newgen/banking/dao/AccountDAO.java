
package com.newgen.banking.dao;

import com.newgen.banking.model.Account;
import com.newgen.banking.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AccountDAO {

    public Account findByAccountId(String accountId)
            throws SQLException {

        String sql = "SELECT * FROM account WHERE account_id = ?";

        try (Connection connection = DBConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    return new Account(
                            resultSet.getString("account_id"),
                            resultSet.getInt("customer_id"),
                            resultSet.getBigDecimal("balance"),
                            resultSet.getString("account_status"));
                }
            }
        }

        return null;
    }

    // Deposit Balance to bank account
    public boolean updateBalance(
            Connection connection,
            String accountId,
            BigDecimal amount) throws SQLException {

        String sql = """
                UPDATE account
                SET balance = balance + ?
                WHERE account_id = ?
                AND account_status = 'ACTIVE'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, amount);
            statement.setString(2, accountId);

            int rowsUpdated = statement.executeUpdate();

            return rowsUpdated == 1;
        }
    }

    // Withdraw balance from bank account
    public boolean withdrawBalance(
            Connection connection,
            String accountId,
            BigDecimal amount) throws SQLException {

        String sql = """
                UPDATE account
                SET balance = balance - ?
                WHERE account_id = ?
                AND account_status = 'ACTIVE'
                AND balance >= ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, amount);
            statement.setString(2, accountId);
            statement.setBigDecimal(3, amount);

            int rowsUpdated = statement.executeUpdate();

            return rowsUpdated == 1;
        }
    }


    //transfer locking
    public Account findByAccountIdForUpdate(
            Connection connection,
            String accountId) throws SQLException {

        String sql = """
                SELECT *
                FROM account
                WHERE account_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return new Account(
                            resultSet.getString("account_id"),
                            resultSet.getInt("customer_id"),
                            resultSet.getBigDecimal("balance"),
                            resultSet.getString("account_status"));
                }
            }
        }

        return null;
    }

}
