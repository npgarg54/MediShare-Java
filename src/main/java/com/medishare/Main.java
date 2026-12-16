package com.medishare;

import com.medishare.dao.DatabaseConnection;
import com.medishare.service.DataSeeder;
import com.medishare.ui.ConsoleMenu;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        System.out.println("Starting MediShare Final Phase v1.0...");
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (Statement statement = connection.createStatement()) {
                statement.executeQuery("SELECT 1 FROM transfer_requests LIMIT 1").close();
                statement.executeQuery("SELECT 1 FROM stock_movements LIMIT 1").close();
            }
            new DataSeeder().seedIfNeeded(connection);
            System.out.println("Database connected. Demo data is ready.\n");
        } catch (SQLException | RuntimeException ex) {
            System.err.println("\nUnable to start MediShare because the database setup failed.");
            System.err.println("Reason: " + ex.getMessage());
            System.err.println("Setup steps:");
            System.err.println("1. Start MySQL Server.");
            System.err.println(
                    "2. For a new database, execute database/schema.sql. For an existing Phase 1 database, execute database/migrations/V2__redistribution.sql.");
            System.err.println(
                    "3. Copy config/db.properties.example to config/db.properties and set your MySQL password.");
            System.err.println("4. Run: mvn clean compile exec:java");
            return;
        }

        try (Scanner scanner = new Scanner(System.in)) {
            new ConsoleMenu(scanner).start();
        }
    }
}
