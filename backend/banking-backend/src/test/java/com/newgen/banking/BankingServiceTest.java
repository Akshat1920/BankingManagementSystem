
package com.newgen.banking;

import com.newgen.banking.model.Transaction;
import com.newgen.banking.service.BankingService;
import com.newgen.banking.util.DBConnection;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BankingServiceTest {

    @Test
    void testDeposit() throws Exception {

        BankingService bankingService = new BankingService();

        String accountId = "ACC1001";
        BigDecimal depositAmount = new BigDecimal("500.00");

        BigDecimal originalBalance;

        try (Connection connection = DBConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT balance FROM account WHERE account_id = ?")) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                originalBalance = resultSet.getBigDecimal("balance");
            }
        }

        Transaction transaction = null;

        try {
            transaction = bankingService.deposit(
                    accountId,
                    depositAmount);

            assertNotNull(transaction);

            assertEquals(
                    "DEPOSIT",
                    transaction.getTransactionType());

            assertEquals(
                    "SUCCESS",
                    transaction.getTransactionStatus());

            try (Connection connection = DBConnection.getConnection();
                    PreparedStatement statement = connection.prepareStatement(
                            "SELECT balance FROM account WHERE account_id = ?")) {

                statement.setString(1, accountId);

                try (ResultSet resultSet = statement.executeQuery()) {

                    resultSet.next();

                    BigDecimal actualBalance = resultSet.getBigDecimal("balance");

                    assertEquals(
                            0,
                            originalBalance.add(depositAmount)
                                    .compareTo(actualBalance));
                }
            }

        } finally {

            if (transaction != null) {

                try (Connection connection = DBConnection.getConnection()) {

                    connection.setAutoCommit(false);

                    try (
                            PreparedStatement update = connection.prepareStatement(
                                    "UPDATE account SET balance = balance - ? WHERE account_id = ?");

                            PreparedStatement deleteAudit = connection.prepareStatement(
                                    "DELETE FROM transaction_audit WHERE transaction_id = ?");

                            PreparedStatement deleteTransaction = connection.prepareStatement(
                                    "DELETE FROM bank_transaction WHERE transaction_id = ?")) {

                        // Restore the original account balance
                        update.setBigDecimal(1, depositAmount);
                        update.setString(2, accountId);
                        update.executeUpdate();

                        // Delete audit record first
                        deleteAudit.setString(1, transaction.getTransactionId());
                        deleteAudit.executeUpdate();

                        // Then delete the transaction record
                        deleteTransaction.setString(1, transaction.getTransactionId());
                        deleteTransaction.executeUpdate();

                        connection.commit();

                    } catch (Exception e) {
                        connection.rollback();
                        throw e;
                    }
                }
            }
        }
    }
}
