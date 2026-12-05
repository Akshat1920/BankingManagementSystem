
package com.newgen.banking.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {

    private String transactionId;
    private String transactionType;
    private BigDecimal amount;
    private String sourceAccountId;
    private String destinationAccountId;
    private String transactionStatus;
    private String description;
    private LocalDateTime createdAt;

    public Transaction(String transactionId, String transactionType,
                       BigDecimal amount, String sourceAccountId,
                       String destinationAccountId, String transactionStatus,
                       String description, LocalDateTime createdAt) {

        this.transactionId = transactionId;
        this.transactionType = transactionType;
        this.amount = amount;
        this.sourceAccountId = sourceAccountId;
        this.destinationAccountId = destinationAccountId;
        this.transactionStatus = transactionStatus;
        this.description = description;
        this.createdAt = createdAt;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getSourceAccountId() {
        return sourceAccountId;
    }

    public String getDestinationAccountId() {
        return destinationAccountId;
    }

    public String getTransactionStatus() {
        return transactionStatus;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
