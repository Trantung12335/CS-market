package com.mycompany.csmarket.dao;

import java.sql.SQLException;

public class UserDAOTest {
    public static void main(String[] args) {
        UserDAO dao = new UserDAO();
        try {
            System.out.println("findUser(nova): " + dao.findUser("nova"));
            System.out.println("findUser(nobody): " + dao.findUser("nobody"));
            System.out.println("login correct: " + dao.login("admin@market.local", "demo123"));
            System.out.println("login wrong: " + dao.login("admin@market.local", "wrong"));
            System.out.println("allUsers: " + dao.allUsers().size() + " users");
            System.out.println("register: " + dao.register("testuser", "test@x.com", "abc123"));
            System.out.println("login new user: " + dao.login("test@x.com", "abc123"));
            dao.setUserStatus("testuser", "SUSPENDED");
            System.out.println("after suspend: " + dao.findUser("testuser"));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }
}