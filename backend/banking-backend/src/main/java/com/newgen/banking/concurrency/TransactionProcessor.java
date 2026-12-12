
package com.newgen.banking.concurrency;

import com.newgen.banking.model.Transaction;
import com.newgen.banking.service.BankingService;

import java.math.BigDecimal;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class TransactionProcessor {

    private final BankingService bankingService = new BankingService();

    private final ThreadPoolExecutor executorService;

    public TransactionProcessor(int numberOfWorkers) {

        if (numberOfWorkers <= 0) {
            throw new IllegalArgumentException(
                    "Number of workers must be greater than zero."
            );
        }

        this.executorService = new ThreadPoolExecutor(
                numberOfWorkers,
                numberOfWorkers,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(100),
                new ThreadPoolExecutor.AbortPolicy()
        );
    }

    // Existing methods: generate transaction IDs automatically

    public Future<Transaction> processDeposit(
            String accountId, BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.deposit(accountId, amount)
        );
    }

    public Future<Transaction> processWithdrawal(
            String accountId, BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.withdraw(accountId, amount)
        );
    }

    public Future<Transaction> processTransfer(
            String sourceAccountId,
            String destinationAccountId,
            BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.transfer(
                        sourceAccountId,
                        destinationAccountId,
                        amount
                )
        );
    }

    // New methods: accept transaction IDs supplied by the caller

    public Future<Transaction> processDeposit(
            String transactionId,
            String accountId,
            BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.deposit(
                        transactionId, accountId, amount
                )
        );
    }

    public Future<Transaction> processWithdrawal(
            String transactionId,
            String accountId,
            BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.withdraw(
                        transactionId, accountId, amount
                )
        );
    }

    public Future<Transaction> processTransfer(
            String transactionId,
            String sourceAccountId,
            String destinationAccountId,
            BigDecimal amount) {

        return executorService.submit(
                () -> bankingService.transfer(
                        transactionId,
                        sourceAccountId,
                        destinationAccountId,
                        amount
                )
        );
    }

    public void shutdown() {
        executorService.shutdown();
    }

    public boolean awaitTermination(long timeout, TimeUnit unit)
            throws InterruptedException {

        return executorService.awaitTermination(timeout, unit);
    }
}
