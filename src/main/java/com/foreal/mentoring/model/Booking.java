package com.foreal.mentoring.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Booking {

    private final String id;
    private final String menteeId;
    private final String slotId;
    private final String classId;
    private final String className;
    private final LocalDate sessionDate;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String mentorName;
    private final String topic;
    private final int stepOrder;
    private final int tokensUsed;
    private BookingStatus status;
    private final LocalDateTime createdAt;

    public Booking(
            String id,
            String menteeId,
            String slotId,
            String classId,
            String className,
            LocalDate sessionDate,
            LocalTime startTime,
            LocalTime endTime,
            String mentorName,
            String topic,
            int stepOrder,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.menteeId = menteeId;
        this.slotId = slotId;
        this.classId = classId != null ? classId : "";
        this.className = className != null ? className : "";
        this.sessionDate = sessionDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.mentorName = mentorName != null ? mentorName : "";
        this.topic = topic != null ? topic : "";
        this.stepOrder = stepOrder;
        this.tokensUsed = 1;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getMenteeId() {
        return menteeId;
    }

    public String getSlotId() {
        return slotId;
    }

    public String getClassId() {
        return classId;
    }

    public String getClassName() {
        return className;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getMentorName() {
        return mentorName;
    }

    public String getTopic() {
        return topic;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    public int getTokensUsed() {
        return tokensUsed;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void cancel() {
        if (this.status == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking is already cancelled");
        }
        this.status = BookingStatus.CANCELLED;
    }
}
