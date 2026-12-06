package com.mycompany.csmarket.model;

import java.time.Instant;

/** An account of the market. */
public class User {
    private final String username;
    private final String email;
    private final transient String password; // transient: Gson never sends it to the browser
    private final Role role;
    private String status = "ACTIVE";        // ACTIVE or SUSPENDED
    private final String joinedAt = Instant.now().toString();

    public User(String username, String email, String password, Role role) {
        this.username = username;
        this.email = email;
        this.password = password; // the database version must keep a hash, not the plain password
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getEmail()    { return email; }
    public Role getRole()       { return role; }

    public boolean isSuspended() {
        return status.equals("SUSPENDED");
    }

    public void setStatus(String status) {
        if (!"ACTIVE".equals(status) && !"SUSPENDED".equals(status)) {
            throw new IllegalArgumentException("Status must be ACTIVE or SUSPENDED.");
        }
        this.status = status;
    }

    /** There is no getPassword(). Other classes can only ask: "is this password correct?" */
    public boolean checkPassword(String text) {
        return password.equals(text);
    }
}
