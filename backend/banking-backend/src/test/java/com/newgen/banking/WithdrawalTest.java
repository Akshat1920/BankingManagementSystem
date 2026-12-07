
package com.newgen.banking;

import com.newgen.banking.service.BankingService;
import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;

import com.newgen.banking.exception.InvalidTransactionException;
import com.newgen.banking.exception.InsufficientBalanceException;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class WithdrawalTest {

    private final BankingService bankingService = new BankingService();

    @Test
    void testSuccessfulWithdrawal() throws Exception {

        Transaction transaction = null;

        try {
            transaction = bankingService.withdraw(
                    "ACC1001",
                    new BigDecimal("500.00"));

            assertNotNull(transaction);

            assertEquals("WITHDRAWAL", transaction.getTransactionType());
            assertEquals("SUCCESS", transaction.getTransactionStatus());

            assertEquals(
                    0,
                    new BigDecimal("500.00").compareTo(transaction.getAmount()));

        } finally {

            if (transaction != null) {

                try (Connection connection = DBConnection.getConnection()) {

                    connection.setAutoCommit(false);

                    try {
                        // Restore the withdrawn amount
                        String updateSQL = """
                                UPDATE account
                                SET balance = balance + 500.00
                                WHERE account_id = 'ACC1001'
                                """;

                        try (PreparedStatement statement = connection.prepareStatement(updateSQL)) {

                            if (statement.executeUpdate() != 1) {
                                throw new SQLException("Account balance restoration failed.");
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


                        // Delete the test transaction
                        String deleteSQL = """
                                DELETE FROM bank_transaction
                                WHERE transaction_id = ?
                                """;


                        try (PreparedStatement statement = connection.prepareStatement(deleteSQL)) {

                            statement.setString(1, transaction.getTransactionId());

                            if (statement.executeUpdate() != 1) {
                                throw new SQLException("Test transaction cleanup failed.");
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
    void testInsufficientBalance() {

        assertThrows(
                InsufficientBalanceException.class,
                () -> bankingService.withdraw(
                        "ACC1001",
                        new BigDecimal("999999.00")));
    }

    @Test
    void testZeroWithdrawal() {

        assertThrows(
                InvalidTransactionException.class,
                () -> bankingService.withdraw(
                        "ACC1001",
                        BigDecimal.ZERO));
    }

    @Test
    void testNegativeWithdrawal() {

        assertThrows(
                InvalidTransactionException.class,
                () -> bankingService.withdraw(
                        "ACC1001",
                        new BigDecimal("-500.00")));
    }
}
