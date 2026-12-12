
package com.newgen.banking.concurrency;

import com.newgen.banking.exception.InsufficientBalanceException;
import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class TransactionProcessorTest {

    @Test
    void testConcurrentWithdrawalsDoNotCauseNegativeBalance()
            throws Exception {

        String accountId = "ACC1001";

        String transactionId1 = "CONCURRENT-WD-7000";
        String transactionId2 = "CONCURRENT-WD-5000";

        BigDecimal initialBalance = new BigDecimal("10000.00");

        // Save the original balance so we can restore it after testing.
        BigDecimal originalBalance = getBalance(accountId);

        TransactionProcessor processor = new TransactionProcessor(2);
        ExecutorService callers = Executors.newFixedThreadPool(2);

        try {
            // Set the account balance to exactly ₹10,000.
            setBalance(accountId, initialBalance);

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            // First thread: withdraw ₹7,000.
            Future<Future<Transaction>> caller1 = callers.submit(() -> {
                ready.countDown();
                start.await();

                return processor.processWithdrawal(
                        transactionId1,
                        accountId,
                        new BigDecimal("7000.00"));
            });

            // Second thread: withdraw ₹5,000.
            Future<Future<Transaction>> caller2 = callers.submit(() -> {
                ready.countDown();
                start.await();

                return processor.processWithdrawal(
                        transactionId2,
                        accountId,
                        new BigDecimal("5000.00"));
            });

            // Wait until both threads are ready.
            assertTrue(ready.await(5, TimeUnit.SECONDS));

            // Release both threads together.
            start.countDown();

            Future<Transaction> withdrawal1 = caller1.get();
            Future<Transaction> withdrawal2 = caller2.get();

            Transaction result1 = null;
            Transaction result2 = null;

            boolean firstFailed = false;
            boolean secondFailed = false;

            try {
                result1 = withdrawal1.get();
            } catch (ExecutionException e) {
                assertInstanceOf(
                        InsufficientBalanceException.class,
                        e.getCause());
                firstFailed = true;
            }

            try {
                result2 = withdrawal2.get();
            } catch (ExecutionException e) {
                assertInstanceOf(
                        InsufficientBalanceException.class,
                        e.getCause());
                secondFailed = true;
            }

            // Exactly one withdrawal must succeed.
            assertNotNull(
                    result1 == null ? result2 : result1,
                    "One withdrawal must succeed.");

            assertTrue(
                    firstFailed ^ secondFailed,
                    "Exactly one withdrawal must fail.");

            // Verify the final database balance.
            BigDecimal finalBalance = getBalance(accountId);

            assertTrue(
                    finalBalance.compareTo(BigDecimal.ZERO) >= 0,
                    "Account balance must never become negative.");

            boolean validBalance =
                    finalBalance.compareTo(new BigDecimal("3000.00")) == 0
                    || finalBalance.compareTo(new BigDecimal("5000.00")) == 0;

            assertTrue(
                    validBalance,
                    "Final balance must be ₹3,000 or ₹5,000.");

        } finally {

            // Stop processing before cleaning database records.
            callers.shutdown();
            processor.shutdown();

            callers.awaitTermination(10, TimeUnit.SECONDS);
            processor.awaitTermination(10, TimeUnit.SECONDS);

            // Remove test records and restore the original balance.
            cleanup(
                    accountId,
                    originalBalance,
                    transactionId1,
                    transactionId2);
        }
    }

    private BigDecimal getBalance(String accountId)
            throws SQLException {

        String sql = """
                SELECT balance
                FROM account
                WHERE account_id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getBigDecimal("balance");
                }

                throw new SQLException("Account not found: " + accountId);
            }
        }
    }

    private void setBalance(String accountId, BigDecimal balance)
            throws SQLException {

        String sql = """
                UPDATE account
                SET balance = ?
                WHERE account_id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setBigDecimal(1, balance);
            statement.setString(2, accountId);

            if (statement.executeUpdate() != 1) {
                throw new SQLException("Could not set test account balance.");
            }
        }
    }

    private void cleanup(
            String accountId,
            BigDecimal originalBalance,
            String transactionId1,
            String transactionId2) throws SQLException {

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Delete audit records first.
                String deleteAuditSQL = """
                        DELETE FROM transaction_audit
                        WHERE transaction_id IN (?, ?)
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteAuditSQL)) {

                    statement.setString(1, transactionId1);
                    statement.setString(2, transactionId2);
                    statement.executeUpdate();
                }

                // Delete transaction records.
                String deleteTransactionSQL = """
                        DELETE FROM bank_transaction
                        WHERE transaction_id IN (?, ?)
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteTransactionSQL)) {

                    statement.setString(1, transactionId1);
                    statement.setString(2, transactionId2);
                    statement.executeUpdate();
                }

                // Restore the original account balance.
                String restoreSQL = """
                        UPDATE account
                        SET balance = ?
                        WHERE account_id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(restoreSQL)) {

                    statement.setBigDecimal(1, originalBalance);
                    statement.setString(2, accountId);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("Could not restore original balance.");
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
