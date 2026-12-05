
package com.newgen.banking.dao;

import com.newgen.banking.model.Account;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class AccountDAOTest {

    @Test
    void testFindByAccountId() throws Exception {

        AccountDAO accountDAO = new AccountDAO();

        Account account = accountDAO.findByAccountId("ACC1001");

        assertNotNull(account, "Account should exist");

        assertEquals("ACC1001", account.getAccountId());
        assertEquals(1, account.getCustomerId());
        assertEquals(
                0,
                new BigDecimal("10000.00").compareTo(account.getBalance())
        );
        assertEquals("ACTIVE", account.getAccountStatus());

        System.out.println("Account retrieved successfully!");
        System.out.println("Account ID: " + account.getAccountId());
        System.out.println("Balance: " + account.getBalance());
    }
}
