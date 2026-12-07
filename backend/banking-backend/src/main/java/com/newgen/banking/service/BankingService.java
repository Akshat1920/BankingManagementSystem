
package com.newgen.banking.service;

import com.newgen.banking.dao.AccountDAO;
import com.newgen.banking.dao.AuditDAO;
import com.newgen.banking.dao.TransactionDAO;
import com.newgen.banking.model.Account;
import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;

import com.newgen.banking.exception.InvalidTransactionException;
import com.newgen.banking.exception.AccountNotFoundException;
import com.newgen.banking.exception.DuplicateTransactionException;
import com.newgen.banking.exception.InsufficientBalanceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BankingService {

        private static final Logger logger = LoggerFactory.getLogger(BankingService.class);

        private final AccountDAO accountDAO = new AccountDAO();
        private final TransactionDAO transactionDAO = new TransactionDAO();
        private final AuditDAO auditDAO = new AuditDAO();

        // generates id randomly
        public Transaction deposit(String accountId, BigDecimal amount)
                        throws SQLException {

                return deposit(UUID.randomUUID().toString(), accountId, amount);
        }

        // New method — accepts an ID from the caller
        public Transaction deposit(
                        String transactionId,
                        String accountId,
                        BigDecimal amount) throws SQLException {

                long startTime = System.currentTimeMillis();
                logger.info("Deposit request received for account: {}", accountId);

                // 1. Validate deposit amount
                if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new InvalidTransactionException(
                                        "Deposit amount must be greater than zero.");
                }

                // 2. Check whether the account exists
                Account account = accountDAO.findByAccountId(accountId);

                if (account == null) {
                        throw new AccountNotFoundException(
                                        "Account not found: " + accountId);
                }

                // 3. Check whether the account is active
                if (!"ACTIVE".equalsIgnoreCase(account.getAccountStatus())) {
                        throw new InvalidTransactionException(
                                        "Account is not active: " + accountId);
                }

                // 4. Generate a unique transaction ID
                // String transactionId = UUID.randomUUID().toString();

                // 5. Start a database transaction
                try (Connection connection = DBConnection.getConnection()) {

                        connection.setAutoCommit(false);

                        try {

                                // Check whether this transaction ID already exists
                                Transaction existingTransaction = transactionDAO.findByTransactionId(connection,
                                                transactionId);

                                if (existingTransaction != null) {
                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }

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

                                // 9. Calculate transaction duration
                                long duration = System.currentTimeMillis() - startTime;

                                // 10. Save audit record using the SAME connection
                                auditDAO.save(
                                                connection,
                                                transactionId,
                                                "DEPOSIT",
                                                "SUCCESS",
                                                duration,
                                                "Deposit to account " + accountId + " amount " + amount);

                                // 11. Commit all database changes
                                connection.commit();

                                logger.info(
                                                "Transaction ID: {} | Account: {} | Operation: DEPOSIT | Amount: {} | Result: SUCCESS | Duration: {} ms",
                                                transactionId, accountId, amount, duration);

                                return transaction;

                        } catch (SQLException | RuntimeException e) {

                                long duration = System.currentTimeMillis() - startTime;

                                logger.error(
                                                "Transaction ID: {} | Account: {} | Operation: DEPOSIT | Result: FAILED | Duration: {} ms | Error: {}",
                                                transactionId, accountId, duration, e.getMessage(), e);

                                // Cancel changes if anything fails
                                connection.rollback();

                                if (e instanceof SQLException sqlException
                                                && isDuplicateKey(sqlException)) {

                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }

                                throw e;
                        }
                }
        }

        // withdraw Money
        public Transaction withdraw(String accountId, BigDecimal amount)
                        throws SQLException {

                return withdraw(UUID.randomUUID().toString(), accountId, amount);
        }

        public Transaction withdraw(
                        String transactionId,
                        String accountId,
                        BigDecimal amount) throws SQLException {

                long startTime = System.currentTimeMillis();

                logger.info("Withdrawal request received for account: {}", accountId);

                // 1. Validate withdrawal amount
                if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new InvalidTransactionException(
                                        "Withdrawal amount must be greater than zero.");
                }

                // 2. Check whether account exists
                Account account = accountDAO.findByAccountId(accountId);

                if (account == null) {
                        throw new AccountNotFoundException(
                                        "Account not found: " + accountId);
                }

                // 3. Check account status
                if (!"ACTIVE".equalsIgnoreCase(account.getAccountStatus())) {
                        throw new InvalidTransactionException(
                                        "Account is not active.");
                }

                // 4. Generate transaction ID
                // String transactionId = UUID.randomUUID().toString();

                // 5. Start database transaction
                try (Connection connection = DBConnection.getConnection()) {

                        connection.setAutoCommit(false);

                        try {

                                Transaction existingTransaction = transactionDAO.findByTransactionId(connection,
                                                transactionId);

                                if (existingTransaction != null) {
                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }

                                // 6. Deduct amount from account
                                boolean updated = accountDAO.withdrawBalance(
                                                connection,
                                                accountId,
                                                amount);

                                if (!updated) {
                                        throw new InsufficientBalanceException(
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

                                // 9. Calculate transaction duration
                                long duration = System.currentTimeMillis() - startTime;

                                // 10. Save audit record using the SAME connection
                                auditDAO.save(
                                                connection,
                                                transactionId,
                                                "WITHDRAWAL",
                                                "SUCCESS",
                                                duration,
                                                "Withdrawal from account " + accountId + " amount " + amount);

                                // 11. Commit all database changes
                                connection.commit();

                                logger.info(
                                                "Transaction ID: {} | Account: {} | Operation: WITHDRAWAL | Amount: {} | Result: SUCCESS | Duration: {} ms",
                                                transactionId, accountId, amount, duration);

                                return transaction;

                        } catch (SQLException | RuntimeException e) {

                                long duration = System.currentTimeMillis() - startTime;

                                logger.error(
                                                "Transaction ID: {} | Account: {} | Operation: WITHDRAWAL | Result: FAILED | Duration: {} ms | Error: {}",
                                                transactionId, accountId, duration, e.getMessage(), e);

                                connection.rollback();

                                if (e instanceof SQLException sqlException
                                                && isDuplicateKey(sqlException)) {

                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }

                                throw e;
                        }
                }
        }

        // Transfer Money Between Accounts
        public Transaction transfer(
                        String sourceAccountId,
                        String destinationAccountId,
                        BigDecimal amount) throws SQLException {

                return transfer(
                                UUID.randomUUID().toString(),
                                sourceAccountId,
                                destinationAccountId,
                                amount);
        }

        public Transaction transfer(
                        String transactionId,
                        String sourceAccountId,
                        String destinationAccountId,
                        BigDecimal amount) throws SQLException {

                long startTime = System.currentTimeMillis();

                logger.info(
                                "Transfer request received | Source: {} | Destination: {} | Amount: {}",
                                sourceAccountId, destinationAccountId, amount);

                // 1. Validate amount
                if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                        throw new InvalidTransactionException(
                                        "Transfer amount must be greater than zero.");
                }

                // 2. Validate account IDs
                if (sourceAccountId == null || destinationAccountId == null
                                || sourceAccountId.isBlank()
                                || destinationAccountId.isBlank()) {
                        throw new InvalidTransactionException(
                                        "Source and destination accounts are required.");
                }

                if (sourceAccountId.equals(destinationAccountId)) {
                        throw new InvalidTransactionException(
                                        "Cannot transfer money to the same account.");
                }

                // String transactionId = UUID.randomUUID().toString();

                // 3. Start database transaction
                try (Connection connection = DBConnection.getConnection()) {

                        connection.setAutoCommit(false);

                        try {

                                Transaction existingTransaction = transactionDAO.findByTransactionId(connection,
                                                transactionId);

                                if (existingTransaction != null) {
                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }
                                // 4. Lock both accounts in consistent order
                                String firstAccountId = sourceAccountId.compareTo(destinationAccountId) < 0
                                                ? sourceAccountId
                                                : destinationAccountId;

                                String secondAccountId = sourceAccountId.compareTo(destinationAccountId) < 0
                                                ? destinationAccountId
                                                : sourceAccountId;

                                Account firstAccount = accountDAO.findByAccountIdForUpdate(
                                                connection, firstAccountId);

                                Account secondAccount = accountDAO.findByAccountIdForUpdate(
                                                connection, secondAccountId);

                                // 5. Identify source and destination accounts
                                Account sourceAccount = sourceAccountId.equals(firstAccountId)
                                                ? firstAccount
                                                : secondAccount;

                                Account destinationAccount = destinationAccountId.equals(firstAccountId)
                                                ? firstAccount
                                                : secondAccount;

                                if (sourceAccount == null) {
                                        throw new AccountNotFoundException(
                                                        "Source account not found: " + sourceAccountId);
                                }

                                if (destinationAccount == null) {
                                        throw new AccountNotFoundException(
                                                        "Destination account not found: " + destinationAccountId);
                                }

                                // 6. Check account status
                                if (!"ACTIVE".equalsIgnoreCase(sourceAccount.getAccountStatus())
                                                || !"ACTIVE".equalsIgnoreCase(
                                                                destinationAccount.getAccountStatus())) {
                                        throw new InvalidTransactionException(
                                                        "Both accounts must be active.");
                                }

                                // 7. Withdraw from source account
                                boolean withdrawn = accountDAO.withdrawBalance(
                                                connection, sourceAccountId, amount);

                                if (!withdrawn) {
                                        throw new InsufficientBalanceException(
                                                        "Insufficient balance.");
                                }

                                // 8. Deposit into destination account
                                boolean deposited = accountDAO.updateBalance(
                                                connection, destinationAccountId, amount);

                                if (!deposited) {
                                        throw new SQLException(
                                                        "Could not credit destination account.");
                                }

                                // 9. Create transaction history
                                Transaction transaction = new Transaction(
                                                transactionId,
                                                "TRANSFER",
                                                amount,
                                                sourceAccountId,
                                                destinationAccountId,
                                                "SUCCESS",
                                                "Account-to-account transfer",
                                                LocalDateTime.now());

                                // 10. Save transaction
                                transactionDAO.save(connection, transaction);

                                // 11. Calculate transaction duration
                                long duration = System.currentTimeMillis() - startTime;

                                // 12. Save audit record using the SAME connection
                                auditDAO.save(
                                                connection,
                                                transactionId,
                                                "TRANSFER",
                                                "SUCCESS",
                                                duration,
                                                "Transfer from " + sourceAccountId
                                                                + " to " + destinationAccountId
                                                                + " amount " + amount);

                                // 13. Commit all database changes
                                connection.commit();

                                logger.info(
                                                "Transaction ID: {} | Source: {} | Destination: {} | Operation: TRANSFER | Amount: {} | Result: SUCCESS | Duration: {} ms",
                                                transactionId, sourceAccountId,
                                                destinationAccountId, amount, duration);

                                return transaction;

                        } catch (SQLException | RuntimeException e) {

                                long duration = System.currentTimeMillis() - startTime;

                                logger.error(
                                                "Transaction ID: {} | Source: {} | Destination: {} | Operation: TRANSFER | Result: FAILED | Duration: {} ms | Error: {}",
                                                transactionId, sourceAccountId,
                                                destinationAccountId, duration, e.getMessage(), e);

                                connection.rollback();

                                if (e instanceof SQLException sqlException
                                                && isDuplicateKey(sqlException)) {

                                        throw new DuplicateTransactionException(
                                                        "Transaction already processed: " + transactionId);
                                }

                                throw e;
                        }
                }
        }

        private boolean isDuplicateKey(SQLException exception) {

                SQLException current = exception;

                while (current != null) {

                        if (current.getErrorCode() == 1062) {
                                return true;
                        }

                        current = current.getNextException();
                }

                return false;
        }

}
