package com.mycompany.csmarket.model;

import java.sql.Timestamp;

/**
 * One row of the "users" table, as a Java object.
 * The password is NOT stored here, so it is never sent to the UI.
 */
public class User {

    // private fields = encapsulation: other classes must use the getters
    private int id;
    private String username;
    private String email;
    private String role;        // "ADMIN" or "MEMBER"
    private String status;      // "ACTIVE" or "SUSPENDED"
    private Timestamp joinedAt; // java.sql.Timestamp (Lecture 9, slide 32)

    // Constructor: the DAO fills all fields from one row of the ResultSet
    public User(int id, String username, String email,
                String role, String status, Timestamp joinedAt) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
        this.status = status;
        this.joinedAt = joinedAt;
    }

    // Getters: other classes can READ the values, but cannot change them
    public int getId()             { return id; }
    public String getUsername()    { return username; }
    public String getEmail()       { return email; }
    public String getRole()        { return role; }
    public String getStatus()      { return status; }
    public Timestamp getJoinedAt() { return joinedAt; }

    // A small helper used by the controller
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isSuspended() {
        return "SUSPENDED".equals(status);
    }

    @Override
    public String toString() {
        return "User{" + id + ", " + username + ", " + role + ", " + status + "}";
    }
}