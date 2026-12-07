
package com.newgen.banking;

import com.newgen.banking.exception.DuplicateTransactionException;
import com.newgen.banking.service.BankingService;
import com.newgen.banking.util.DBConnection;

import org.junit.jupiter.api.Test;

import com.newgen.banking.concurrency.TransactionProcessor;
import com.newgen.banking.model.Transaction;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class IdempotencyTest {

    private final BankingService bankingService = new BankingService();

    @Test
    void testDuplicateDepositDoesNotUpdateBalanceTwice() throws Exception {

        String accountId = "ACC1001";
        String transactionId = UUID.randomUUID().toString();
        BigDecimal depositAmount = new BigDecimal("500.00");

        BigDecimal originalBalance = getBalance(accountId);

        try {
            // First request should succeed
            bankingService.deposit(
                    transactionId, accountId, depositAmount);

            // Second request with the same ID should be rejected
            assertThrows(
                    DuplicateTransactionException.class,
                    () -> bankingService.deposit(
                            transactionId, accountId, depositAmount));

            // Check that the amount was credited only once
            BigDecimal actualBalance = getBalance(accountId);

            BigDecimal expectedBalance = originalBalance.add(depositAmount);

            assertEquals(
                    0,
                    expectedBalance.compareTo(actualBalance),
                    "Balance should increase only once.");

        } finally {
            // Restore original balance and remove test transaction
            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    String updateSql = """
                            UPDATE account
                            SET balance = ?
                            WHERE account_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {

                        statement.setBigDecimal(1, originalBalance);
                        statement.setString(2, accountId);
                        statement.executeUpdate();
                    }

                    String deleteAuditSql = """
                            DELETE FROM transaction_audit
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteAuditSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    String deleteSql = """
                            DELETE FROM bank_transaction
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    connection.commit();

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                }
            }
        }
    }

    @Test
    void testDuplicateWithdrawalDoesNotDeductBalanceTwice() throws Exception {

        String accountId = "ACC1001";
        String transactionId = UUID.randomUUID().toString();
        BigDecimal withdrawalAmount = new BigDecimal("500.00");

        BigDecimal originalBalance = getBalance(accountId);

        try {
            // First withdrawal should succeed
            bankingService.withdraw(
                    transactionId, accountId, withdrawalAmount);

            // Second withdrawal with the same ID should be rejected
            assertThrows(
                    DuplicateTransactionException.class,
                    () -> bankingService.withdraw(
                            transactionId, accountId, withdrawalAmount));

            // Verify that money was deducted only once
            BigDecimal actualBalance = getBalance(accountId);

            BigDecimal expectedBalance = originalBalance.subtract(withdrawalAmount);

            assertEquals(
                    0,
                    expectedBalance.compareTo(actualBalance),
                    "Balance should decrease only once.");

        } finally {
            // Restore original balance and remove test transaction
            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    String updateSql = """
                            UPDATE account
                            SET balance = ?
                            WHERE account_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {

                        statement.setBigDecimal(1, originalBalance);
                        statement.setString(2, accountId);
                        statement.executeUpdate();
                    }

                    String deleteAuditSql = """
                            DELETE FROM transaction_audit
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteAuditSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    String deleteSql = """
                            DELETE FROM bank_transaction
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    connection.commit();

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                }
            }
        }
    }

    @Test
    void testDuplicateTransferDoesNotTransferMoneyTwice() throws Exception {

        String sourceAccountId = "ACC1001";
        String destinationAccountId = "ACC1002";
        String transactionId = UUID.randomUUID().toString();
        BigDecimal transferAmount = new BigDecimal("500.00");

        BigDecimal originalSourceBalance = getBalance(sourceAccountId);
        BigDecimal originalDestinationBalance = getBalance(destinationAccountId);

        try {
            // First transfer should succeed
            bankingService.transfer(
                    transactionId,
                    sourceAccountId,
                    destinationAccountId,
                    transferAmount);

            // Second transfer with the same ID should be rejected
            assertThrows(
                    DuplicateTransactionException.class,
                    () -> bankingService.transfer(
                            transactionId,
                            sourceAccountId,
                            destinationAccountId,
                            transferAmount));

            BigDecimal actualSourceBalance = getBalance(sourceAccountId);
            BigDecimal actualDestinationBalance = getBalance(destinationAccountId);

            assertEquals(
                    0,
                    originalSourceBalance.subtract(transferAmount)
                            .compareTo(actualSourceBalance),
                    "Source balance should decrease only once.");

            assertEquals(
                    0,
                    originalDestinationBalance.add(transferAmount)
                            .compareTo(actualDestinationBalance),
                    "Destination balance should increase only once.");

        } finally {
            try (Connection connection = DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try {
                    String updateSql = """
                            UPDATE account
                            SET balance = ?
                            WHERE account_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {

                        statement.setBigDecimal(1, originalSourceBalance);
                        statement.setString(2, sourceAccountId);
                        statement.executeUpdate();

                        statement.setBigDecimal(1, originalDestinationBalance);
                        statement.setString(2, destinationAccountId);
                        statement.executeUpdate();
                    }

                    String deleteAuditSql = """
                            DELETE FROM transaction_audit
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteAuditSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    String deleteSql = """
                            DELETE FROM bank_transaction
                            WHERE transaction_id = ?
                            """;

                    try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                        statement.setString(1, transactionId);
                        statement.executeUpdate();
                    }

                    connection.commit();

                } catch (Exception e) {
                    connection.rollback();
                    throw e;
                }
            }
        }
    }

    private BigDecimal getBalance(String accountId) throws Exception {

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
            }
        }

        throw new IllegalStateException("Account not found: " + accountId);
    }

    @Test
    void testConcurrentDuplicateDepositsAreProcessedOnlyOnce()
            throws Exception {

        String accountId = "ACC1001";
        String transactionId = "TXN-SAME-" + java.util.UUID.randomUUID();

        BigDecimal amount = new BigDecimal("500.00");
        BigDecimal originalBalance = getBalance(accountId);

        TransactionProcessor processor = new TransactionProcessor(2);

        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger duplicateCount = new AtomicInteger(0);

        try {
            Future<?> firstRequest = java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    startSignal.await();
                    processor.processDeposit(
                            transactionId, accountId, amount).get();
                    successCount.incrementAndGet();

                } catch (ExecutionException e) {
                    if (e.getCause() instanceof com.newgen.banking.exception.DuplicateTransactionException) {
                        duplicateCount.incrementAndGet();
                    } else {
                        throw new RuntimeException(e.getCause());
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            Future<?> secondRequest = java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    startSignal.await();
                    processor.processDeposit(
                            transactionId, accountId, amount).get();
                    successCount.incrementAndGet();

                } catch (ExecutionException e) {
                    if (e.getCause() instanceof com.newgen.banking.exception.DuplicateTransactionException) {
                        duplicateCount.incrementAndGet();
                    } else {
                        throw new RuntimeException(e.getCause());
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            startSignal.countDown();

            firstRequest.get(10, TimeUnit.SECONDS);
            secondRequest.get(10, TimeUnit.SECONDS);

            assertEquals(1, successCount.get());
            assertEquals(1, duplicateCount.get());

            assertEquals(
                    originalBalance.add(amount),
                    getBalance(accountId));

        } finally {
            processor.shutdown();
            processor.awaitTermination(10, TimeUnit.SECONDS);

            try (var connection = com.newgen.banking.util.DBConnection.getConnection()) {

                connection.setAutoCommit(false);

                try (var statement = connection.prepareStatement(
                        "DELETE FROM transaction_audit WHERE transaction_id = ?")) {

                    statement.setString(1, transactionId);
                    statement.executeUpdate();
                }

                try (var statement = connection.prepareStatement(
                        "DELETE FROM bank_transaction WHERE transaction_id = ?")) {

                    statement.setString(1, transactionId);
                    statement.executeUpdate();
                }

                try (var statement = connection.prepareStatement(
                        "UPDATE account SET balance = ? WHERE account_id = ?")) {

                    statement.setBigDecimal(1, originalBalance);
                    statement.setString(2, accountId);
                    statement.executeUpdate();
                }

                connection.commit();
            }
        }
    }

}
