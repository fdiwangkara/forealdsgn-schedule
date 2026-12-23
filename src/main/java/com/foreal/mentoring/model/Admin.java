package com.foreal.mentoring.model;

import java.util.Set;

public class Admin extends Account {

    private static final Set<String> ADMIN_PERMISSIONS = Set.of(
            "MANAGE_SLOTS",
            "GRANT_MONTHLY_TOKENS",
            "VIEW_ALL_SLOTS",
            "VIEW_ALL_BOOKINGS"
    );

    private String division;

    public Admin(String id, String username, String fullName, String email, String division) {
        this(id, username, "admin123", fullName, email, division);
    }

    public Admin(String id, String username, String password, String fullName, String email, String division) {
        super(id, username, password, fullName, email);
        this.division = requireNonBlank(division, "Admin division is required");
    }

    public String getDivision() {
        return division;
    }

    public void setDivision(String division) {
        this.division = requireNonBlank(division, "Admin division cannot be empty");
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public Set<String> getPermissions() {
        return ADMIN_PERMISSIONS;
    }

    @Override
    public String getDashboardSummary() {
        return String.format("Admin[%s - %s, division=%s, login=%s]",
                getId(), getFullName(), division, isLoggedIn());
    }
}
