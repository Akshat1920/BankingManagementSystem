
package com.newgen.banking.dao;

import com.newgen.banking.model.Account;
import com.newgen.banking.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AccountDAO {

    public Account findByAccountId(String accountId)
            throws SQLException {

        String sql = "SELECT * FROM account WHERE account_id = ?";

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, accountId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    return new Account(
                            resultSet.getString("account_id"),
                            resultSet.getInt("customer_id"),
                            resultSet.getBigDecimal("balance"),
                            resultSet.getString("account_status")
                    );
                }
            }
        }

        return null;
    }
}
