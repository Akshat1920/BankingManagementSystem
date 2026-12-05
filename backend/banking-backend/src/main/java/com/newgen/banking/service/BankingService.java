
package com.newgen.banking.service;

import com.newgen.banking.dao.AccountDAO;
import com.newgen.banking.dao.TransactionDAO;
import com.newgen.banking.model.Account;
import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

public class BankingService {

    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();


    //Deposit Money
    public Transaction deposit(
            String accountId,
            BigDecimal amount) throws SQLException {

        // 1. Validate deposit amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Deposit amount must be greater than zero.");
        }

        // 2. Check whether the account exists
        Account account = accountDAO.findByAccountId(accountId);

        if (account == null) {
            throw new SQLException("Account not found: " + accountId);
        }

        // 3. Check whether the account is active
        if (!"ACTIVE".equalsIgnoreCase(account.getAccountStatus())) {
            throw new SQLException("Account is not active: " + accountId);
        }

        // 4. Generate a unique transaction ID
        String transactionId = UUID.randomUUID().toString();

        // 5. Start a database transaction
        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                // 6. Update the account balance
                boolean updated = accountDAO.updateBalance(
                        connection,
                        accountId,
                        amount);

                if (!updated) {
                    throw new SQLException(
                            "Account could not be updated.");
                }

                // 7. Create transaction history record
                Transaction transaction = new Transaction(
                        transactionId,
                        "DEPOSIT",
                        amount,
                        null,
                        accountId,
                        "SUCCESS",
                        "Cash deposit",
                        LocalDateTime.now());

                // 8. Save transaction using the SAME connection
                transactionDAO.save(connection, transaction);

                // 9. Permanently save both operations
                connection.commit();

                return transaction;

            } catch (SQLException | RuntimeException e) {

                // Cancel changes if anything fails
                connection.rollback();

                throw e;
            }
        }
    }

    //withdraw Money
    public Transaction withdraw(
            String accountId,
            BigDecimal amount) throws SQLException {

        // 1. Validate withdrawal amount
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Withdrawal amount must be greater than zero.");
        }

        // 2. Check whether account exists
        Account account = accountDAO.findByAccountId(accountId);

        if (account == null) {
            throw new SQLException("Account not found: " + accountId);
        }

        // 3. Check account status
        if (!"ACTIVE".equalsIgnoreCase(account.getAccountStatus())) {
            throw new SQLException("Account is not active.");
        }

        // 4. Generate transaction ID
        String transactionId = UUID.randomUUID().toString();

        // 5. Start database transaction
        try (Connection connection = DBConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                // 6. Deduct amount from account
                boolean updated = accountDAO.withdrawBalance(
                        connection,
                        accountId,
                        amount);

                if (!updated) {
                    throw new SQLException(
                            "Insufficient balance or account unavailable.");
                }

                // 7. Create transaction history
                Transaction transaction = new Transaction(
                        transactionId,
                        "WITHDRAWAL",
                        amount,
                        accountId,
                        null,
                        "SUCCESS",
                        "Cash withdrawal",
                        LocalDateTime.now());

                // 8. Save transaction
                transactionDAO.save(connection, transaction);

                // 9. Commit changes
                connection.commit();

                return transaction;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }
        }
    }

}
