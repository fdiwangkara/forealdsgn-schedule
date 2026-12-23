package com.foreal.mentoring.model;

import java.time.YearMonth;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class Mentee extends Account {

    private static final Set<String> MENTEE_PERMISSIONS = Set.of(
            "VIEW_AVAILABLE_SLOTS",
            "BOOK_SESSION",
            "VIEW_OWN_BOOKINGS"
    );

    private String whatsappNumber;
    private final Map<CourseMonthKey, Integer> courseMonthlyTokens = new TreeMap<>();

    public Mentee(String id, String username, String fullName, String email, String whatsappNumber) {
        this(id, username, "foreal123", fullName, email, whatsappNumber);
    }

    public Mentee(String id, String username, String password, String fullName, String email, String whatsappNumber) {
        super(id, username, password, fullName, email);
        this.whatsappNumber = requireNonBlank(whatsappNumber, "WhatsApp number is required");
    }

    public String getWhatsappNumber() {
        return whatsappNumber;
    }

    public void setWhatsappNumber(String whatsappNumber) {
        this.whatsappNumber = requireNonBlank(whatsappNumber, "WhatsApp number cannot be empty");
    }

    public int getTokenBalance() {
        return courseMonthlyTokens.values().stream().mapToInt(Integer::intValue).sum();
    }

    public int getTokenBalanceFor(String classId, YearMonth month) {
        if (classId == null || classId.isBlank() || month == null) {
            return 0;
        }
        return courseMonthlyTokens.getOrDefault(new CourseMonthKey(classId, month), 0);
    }

    public Map<CourseMonthKey, Integer> getCourseMonthlyTokens() {
        return Collections.unmodifiableMap(courseMonthlyTokens);
    }

    public void grantMonthlyTokens(String classId, int amount, YearMonth month) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Token amount must be greater than 0");
        }
        CourseMonthKey key = new CourseMonthKey(classId, month);
        courseMonthlyTokens.merge(key, amount, Integer::sum);
    }

    public void consumeOneToken(String classId, YearMonth targetMonth) {
        if (!hasAvailableTokenFor(classId, targetMonth)) {
            throw new IllegalStateException("Insufficient token balance for class " + classId + " in " + targetMonth);
        }
        CourseMonthKey key = new CourseMonthKey(classId, targetMonth);
        int remaining = courseMonthlyTokens.get(key) - 1;
        if (remaining <= 0) {
            courseMonthlyTokens.remove(key);
        } else {
            courseMonthlyTokens.put(key, remaining);
        }
    }

    public void refundOneToken(String classId, YearMonth targetMonth) {
        if (classId != null && !classId.isBlank() && targetMonth != null) {
            courseMonthlyTokens.merge(new CourseMonthKey(classId, targetMonth), 1, Integer::sum);
        }
    }

    public boolean hasAvailableTokenFor(String classId, YearMonth month) {
        return getTokenBalanceFor(classId, month) >= 1;
    }

    @Override
    public Role getRole() {
        return Role.MENTEE;
    }

    @Override
    public Set<String> getPermissions() {
        return MENTEE_PERMISSIONS;
    }

    @Override
    public String getDashboardSummary() {
        return String.format("Mentee[%s - %s, WA=%s, totalToken=%d, allocations=%s, login=%s]",
                getId(), getFullName(), whatsappNumber, getTokenBalance(), courseMonthlyTokens, isLoggedIn());
    }
}
