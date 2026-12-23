package com.foreal.mentoring.model;

import java.util.Objects;
import java.util.Set;

public abstract class Account {

    private final String id;
    private final String username;
    private String password;
    private String fullName;
    private String email;
    private boolean loggedIn;

    protected Account(String id, String username, String fullName, String email) {
        this(id, username, "foreal123", fullName, email);
    }

    protected Account(String id, String username, String password, String fullName, String email) {
        this.id = requireNonBlank(id, "Account ID is required");
        this.username = requireNonBlank(username, "Username is required");
        this.password = requireNonBlank(password, "Password is required");
        this.fullName = requireNonBlank(fullName, "Full name is required");
        this.email = requireNonBlank(email, "Email is required");
        this.loggedIn = false;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public boolean verifyPassword(String rawPassword) {
        return rawPassword != null && this.password.equals(rawPassword);
    }

    public void setPassword(String newPassword) {
        this.password = requireNonBlank(newPassword, "Password cannot be empty");
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = requireNonBlank(fullName, "Full name cannot be empty");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = requireNonBlank(email, "Email cannot be empty");
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void login() {
        this.loggedIn = true;
    }

    public void logout() {
        this.loggedIn = false;
    }

    public abstract Role getRole();

    public abstract Set<String> getPermissions();

    public abstract String getDashboardSummary();

    public boolean hasPermission(String permission) {
        return permission != null && getPermissions().contains(permission);
    }

    protected static String requireNonBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Account other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
