
package com.newgen.banking.dao;

import com.newgen.banking.model.Transaction;
import com.newgen.banking.util.DBConnection;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionDAOTest {

    @Test
    void testSaveAndFindTransaction() throws Exception {

        TransactionDAO transactionDAO = new TransactionDAO();

        String transactionId = "TEST-" + UUID.randomUUID();

        Transaction transaction = new Transaction(
                transactionId,
                "DEPOSIT",
                new BigDecimal("500.00"),
                null,
                "ACC1001",
                "SUCCESS",
                "DAO test transaction",
                LocalDateTime.now()
        );

        try {
            // Save transaction in MySQL
            transactionDAO.save(transaction);

            // Retrieve transaction from MySQL
            Transaction savedTransaction =
                    transactionDAO.findByTransactionId(transactionId);

            // Verify retrieved transaction
            assertNotNull(savedTransaction);
            assertEquals(transactionId,
                    savedTransaction.getTransactionId());
            assertEquals("DEPOSIT",
                    savedTransaction.getTransactionType());
            assertEquals(0,
                    new BigDecimal("500.00")
                            .compareTo(savedTransaction.getAmount()));
            assertEquals("ACC1001",
                    savedTransaction.getDestinationAccountId());
            assertEquals("SUCCESS",
                    savedTransaction.getTransactionStatus());

            System.out.println("Transaction saved and retrieved successfully!");

        } finally {
            // Remove test record so it doesn't pollute the database
            try (Connection connection = DBConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM bank_transaction WHERE transaction_id = ?")) {

                statement.setString(1, transactionId);
                statement.executeUpdate();
            }
        }
    }
}
