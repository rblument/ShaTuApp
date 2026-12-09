package edu.regis.shatu.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks that MySqlDAO does not write the value it binds to the console.
 *
 * No database is needed. The statement is a proxy that does nothing except
 * record the calls made on it.
 */
@DisplayName("MySqlDAO console output tests")
public class MySqlDAOOutputTest {

    private static final String USER_ID = "console.check.user@example.test";

    @Test
    void sqlTypeCoerceDoesNotPrintTheValue() throws Exception {
        List<String> calls = new ArrayList<>();
        PreparedStatement stmt = (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[] { PreparedStatement.class },
                (proxy, method, args) -> {
                    calls.add(method.getName() + Arrays.toString(args));
                    return null;
                });

        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PreparedStatement returned;
        try {
            System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
            returned = MySqlDAO.sqlTypeCoerce(USER_ID, stmt);
        } finally {
            System.setOut(original);
        }

        // The value is still bound to the statement.
        assertSame(stmt, returned);
        assertEquals(List.of("setString[1, " + USER_ID + "]"), calls);

        // The value is not written to the console.
        String printed = captured.toString(StandardCharsets.UTF_8);
        assertFalse(printed.contains(USER_ID), "The console output holds the user id: " + printed);
    }
}
