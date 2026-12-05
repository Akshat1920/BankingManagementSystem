
package com.newgen.banking.model;

import java.math.BigDecimal;

public class Account {

    private String accountId;
    private int customerId;
    private BigDecimal balance;
    private String accountStatus;

    public Account(String accountId, int customerId,
                   BigDecimal balance, String accountStatus) {
        this.accountId = accountId;
        this.customerId = customerId;
        this.balance = balance;
        this.accountStatus = accountStatus;
    }

    public String getAccountId() {
        return accountId;
    }

    public int getCustomerId() {
        return customerId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }
}
