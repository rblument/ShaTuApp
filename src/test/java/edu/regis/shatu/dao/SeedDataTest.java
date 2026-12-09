/*
 * SHATU: SHA-256 Tutor
 *
 *  (C) Johanna & Richard Blumenthal, All rights reserved
 *
 *  Unauthorized use, duplication or distribution without the authors'
 *  permission is strictly prohibited.
 *
 *  Unless required by applicable law or agreed to in writing, this
 *  software is distributed on an "AS IS" basis without warranties
 *  or conditions of any kind, either expressed or implied.
 */
package edu.regis.shatu.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks some of the Task and Step rows that setup_ShaTuDB.sql inserts. The
 * tests are skipped when ShaTuDB is not reachable.
 *
 * A database that was made with an older copy of the script keeps its old rows,
 * so run the script again before running these tests.
 */
@DisplayName("Seed data tests")
public class SeedDataTest {

    @BeforeEach
    void setUp() {
        // Creating a DAO is what sets MySqlDAO.URL from the properties file.
        new ProblemDAO();

        boolean reachable = false;
        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM Step")) {
            stmt.executeQuery();
            reachable = true;
        } catch (Exception e) {
            // Not reachable, or setup_ShaTuDB.sql has not been run
        }
        assumeTrue(reachable, "ShaTuDB with the Step table is not available");
    }

    /** Run the query and return each row as an array of its int columns. */
    private static List<int[]> intRows(String sql, int columns) throws Exception {
        List<int[]> rows = new ArrayList<>();

        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                int[] row = new int[columns];
                for (int i = 0; i < columns; i++) {
                    row[i] = rs.getInt(i + 1);
                }
                rows.add(row);
            }
        }

        return rows;
    }

    @Test
    @DisplayName("the Add One Bit step exercises the Add One Bit component")
    void addOneBitStepPointsToItsComponent() throws Exception {
        List<int[]> steps = intRows("SELECT ExercisedComponentId FROM Step WHERE Id = 2", 1);

        assertEquals(1, steps.size());
        assertEquals(110, steps.get(0)[0]);

        try (Connection conn = DriverManager.getConnection(MySqlDAO.URL);
                PreparedStatement stmt = conn.prepareStatement("SELECT Title FROM KnowledgeComponent WHERE Id = 110");
                ResultSet rs = stmt.executeQuery()) {
            assertTrue(rs.next(), "KnowledgeComponent 110 is missing");
            assertEquals("Add One Bit", rs.getString(1));
        }
    }

    @Test
    @DisplayName("Add Bits has one task at SequenceIndex 16 and one step that exercises component 220")
    void addBitsHasOneTaskAndOneStep() throws Exception {
        List<int[]> tasks = intRows("SELECT Id, SequenceIndex FROM Task WHERE ExampleType = 'ADD_BITS'", 2);

        assertEquals(1, tasks.size());
        assertEquals(240, tasks.get(0)[0]);
        assertEquals(16, tasks.get(0)[1]);

        List<int[]> steps = intRows(
                "SELECT Id, TaskId, ExercisedComponentId FROM Step WHERE StepSubType = 'ADD_BITS'", 3);

        assertEquals(1, steps.size());
        assertEquals(240, steps.get(0)[0]);
        assertEquals(240, steps.get(0)[1]);
        assertEquals(220, steps.get(0)[2]);
    }
}
