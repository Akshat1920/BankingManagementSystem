
package com.newgen.banking;

import com.newgen.banking.util.DBConnection;
import org.junit.jupiter.api.Test;

import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class DBConnectionTest {

    @Test
    void testDatabaseConnection() throws Exception {

        try (Connection connection = DBConnection.getConnection()) {

            assertNotNull(connection);
            assertFalse(connection.isClosed());

            System.out.println("MySQL Database Connected Successfully!");
        }
    }
}
