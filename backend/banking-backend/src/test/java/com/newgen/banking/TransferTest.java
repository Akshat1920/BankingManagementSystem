
package com.newgen.banking;

import com.newgen.banking.model.Transaction;
import com.newgen.banking.service.BankingService;
import com.newgen.banking.util.DBConnection;

import org.junit.jupiter.api.Test;

import com.newgen.banking.exception.InvalidTransactionException;
import com.newgen.banking.exception.InsufficientBalanceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class TransferTest {

    private final BankingService bankingService = new BankingService();

    private BigDecimal getBalance(String accountId) throws SQLException {

        String sql = "SELECT balance FROM account WHERE account_id = ?";

        try (Connection connection = DBConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getBigDecimal("balance");
            }
        }
    }

    @Test
    void testSuccessfulTransfer() throws Exception {

        BigDecimal sourceBefore = getBalance("ACC1001");
        BigDecimal destinationBefore = getBalance("ACC1002");

        Transaction transaction = null;

        try {
            transaction = bankingService.transfer(
                    "ACC1001",
                    "ACC1002",
                    new BigDecimal("1000.00"));

            assertNotNull(transaction);
            assertEquals("TRANSFER", transaction.getTransactionType());
            assertEquals("SUCCESS", transaction.getTransactionStatus());

            assertEquals(
                    0,
                    sourceBefore.subtract(new BigDecimal("1000.00"))
                            .compareTo(getBalance("ACC1001")));

            assertEquals(
                    0,
                    destinationBefore.add(new BigDecimal("1000.00"))
                            .compareTo(getBalance("ACC1002")));

        } finally {

            if (transaction != null) {
                try (Connection connection = DBConnection.getConnection()) {

                    connection.setAutoCommit(false);

                    try {
                        String restoreSQL = """
                                UPDATE account
                                SET balance = CASE
                                    WHEN account_id = 'ACC1001'
                                        THEN balance + 1000.00
                                    WHEN account_id = 'ACC1002'
                                        THEN balance - 1000.00
                                END
                                WHERE account_id IN ('ACC1001', 'ACC1002')
                                """;

                        try (PreparedStatement statement = connection.prepareStatement(restoreSQL)) {
                            if (statement.executeUpdate() != 2) {
                                throw new SQLException(
                                        "Could not restore test balances.");
                            }
                        }
                        // Delete the audit record first
                        String deleteAuditSQL = """
                                DELETE FROM transaction_audit
                                WHERE transaction_id = ?
                                """;

                        try (PreparedStatement statement = connection.prepareStatement(deleteAuditSQL)) {

                            statement.setString(1, transaction.getTransactionId());
                            statement.executeUpdate();
                        }

                        String deleteSQL = """
                                DELETE FROM bank_transaction
                                WHERE transaction_id = ?
                                """;

                        try (PreparedStatement statement = connection.prepareStatement(deleteSQL)) {
                            statement.setString(
                                    1, transaction.getTransactionId());

                            if (statement.executeUpdate() != 1) {
                                throw new SQLException(
                                        "Could not delete test transaction.");
                            }
                        }

                        connection.commit();

                    } catch (SQLException e) {
                        connection.rollback();
                        throw e;
                    }
                }
            }
        }
    }

    @Test
    void testSameAccountTransfer() {

        assertThrows(
                InvalidTransactionException.class,
                () -> bankingService.transfer(
                        "ACC1001",
                        "ACC1001",
                        new BigDecimal("500.00")));
    }

    @Test
    void testZeroAmountTransfer() {

        assertThrows(
                InvalidTransactionException.class,
                () -> bankingService.transfer(
                        "ACC1001",
                        "ACC1002",
                        BigDecimal.ZERO));
    }

    @Test
    void testInsufficientBalanceTransfer() {

        assertThrows(
                InsufficientBalanceException.class,
                () -> bankingService.transfer(
                        "ACC1001",
                        "ACC1002",
                        new BigDecimal("999999.00")));
    }
}
