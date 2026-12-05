package com.mycompany.csmarket.dao;

import java.sql.*;

public class ConnectionTest {
    public static void main(String[] args) {
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            System.out.println("Connected! Number of users: " + rs.getInt(1));
        } catch (SQLException e) {
            System.out.println("Connection failed: " + e.getMessage());
        }
    }
}