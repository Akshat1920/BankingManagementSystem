
package com.newgen.banking.dao;

import com.newgen.banking.model.Account;
import com.newgen.banking.util.DBConnection;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.*;

class AccountDAOTest {

    @Test
    void testFindByAccountId() throws Exception {

        AccountDAO accountDAO = new AccountDAO();

        Account account = accountDAO.findByAccountId("ACC1001");

        assertNotNull(account, "Account should exist");

        assertEquals("ACC1001", account.getAccountId());
        assertEquals(1, account.getCustomerId());
        assertNotNull(account.getBalance());

        assertTrue(
                account.getBalance().compareTo(BigDecimal.ZERO) >= 0,
                "Account balance should not be negative");
        assertEquals("ACTIVE", account.getAccountStatus());

        System.out.println("Account retrieved successfully!");
        System.out.println("Account ID: " + account.getAccountId());
        System.out.println("Balance: " + account.getBalance());
    }

    @Test
    void testUpdateBalanceAndRollback() throws Exception {

        AccountDAO accountDAO = new AccountDAO();

        BigDecimal originalBalance = accountDAO.findByAccountId("ACC1001").getBalance();

        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                boolean updated = accountDAO.updateBalance(
                        connection,
                        "ACC1001",
                        new BigDecimal("500.00"));

                assertTrue(updated);

                String sql = "SELECT balance FROM account WHERE account_id = ?";

                try (PreparedStatement statement = connection.prepareStatement(sql)) {

                    statement.setString(1, "ACC1001");

                    try (ResultSet resultSet = statement.executeQuery()) {

                        resultSet.next();

                        BigDecimal updatedBalance = resultSet.getBigDecimal("balance");

                        assertTrue(
                                updatedBalance.compareTo(
                                        originalBalance.add(
                                                new BigDecimal("500.00"))) == 0);
                    }
                }

            } finally {
                connection.rollback();
            }
        }

        BigDecimal finalBalance = accountDAO.findByAccountId("ACC1001").getBalance();

        assertTrue(finalBalance.compareTo(originalBalance) == 0);
    }
}
