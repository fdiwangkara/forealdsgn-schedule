package com.foreal.mentoring.model;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.Objects;

public record CourseMonthKey(String classId, YearMonth month) implements Comparable<CourseMonthKey> {

    private static final Comparator<CourseMonthKey> ORDER =
            Comparator.comparing(CourseMonthKey::month).thenComparing(CourseMonthKey::classId);

    public CourseMonthKey {
        if (classId == null || classId.trim().isEmpty()) {
            throw new IllegalArgumentException("Class ID is required");
        }
        if (month == null) {
            throw new IllegalArgumentException("Target month is required");
        }
        classId = classId.trim();
    }

    @Override
    public int compareTo(CourseMonthKey other) {
        return ORDER.compare(this, other);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CourseMonthKey other)) return false;
        return Objects.equals(classId, other.classId) && Objects.equals(month, other.month);
    }
}
