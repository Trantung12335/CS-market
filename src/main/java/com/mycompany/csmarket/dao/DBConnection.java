package com.mycompany.csmarket.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Opens a connection to the PostgreSQL database "csmarket".
 * Every DAO class calls DBConnection.getConnection() to talk to the database.
 */
public class DBConnection {

    // private static final = only this class can read them, and they never change
    private static final String URL = "jdbc:postgresql://localhost:5432/csmarket";
    private static final String USER = "postgres";
    private static final String PASSWORD = "123456";   // <-- change to your own password

    // private constructor: nobody needs to create a DBConnection object
    private DBConnection() { }

    public static Connection getConnection() throws SQLException {
        try {
            // Load the driver class (like Lecture 9, slide 33)
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL driver not found", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}