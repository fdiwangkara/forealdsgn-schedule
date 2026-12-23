package com.foreal.mentoring.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class MentoringSlot {

    private final String id;
    private final String classId;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String mentorName;
    private String topic;
    private SlotStatus status;
    private String bookedByMenteeId;

    public MentoringSlot(
            String id,
            String classId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String mentorName,
            String topic
    ) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Slot ID is required");
        }
        if (classId == null || classId.trim().isEmpty()) {
            throw new IllegalArgumentException("Class ID is required");
        }
        validateSchedule(date, startTime, endTime);
        if (mentorName == null || mentorName.trim().isEmpty()) {
            throw new IllegalArgumentException("Mentor name is required");
        }
        if (topic == null || topic.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic is required");
        }

        this.id = id.trim();
        this.classId = classId.trim();
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
        this.mentorName = mentorName.trim();
        this.topic = topic.trim();
        this.status = SlotStatus.AVAILABLE;
        this.bookedByMenteeId = null;
    }

    private static void validateSchedule(LocalDate date, LocalTime startTime, LocalTime endTime) {
        if (date == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException("Date, start time, and end time are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
    }

    public String getId() {
        return id;
    }

    public String getClassId() {
        return classId;
    }

    public LocalDate getDate() {
        return date;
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

    public SlotStatus getStatus() {
        return status;
    }

    public String getBookedByMenteeId() {
        return bookedByMenteeId;
    }

    public void updateDetails(
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String mentorName,
            String topic,
            SlotStatus status
    ) {
        if (this.status == SlotStatus.BOOKED) {
            throw new IllegalStateException("Booked slot cannot be modified");
        }
        LocalDate nextDate = date != null ? date : this.date;
        LocalTime nextStart = startTime != null ? startTime : this.startTime;
        LocalTime nextEnd = endTime != null ? endTime : this.endTime;
        validateSchedule(nextDate, nextStart, nextEnd);

        this.date = nextDate;
        this.startTime = nextStart;
        this.endTime = nextEnd;
        if (mentorName != null && !mentorName.trim().isEmpty()) {
            this.mentorName = mentorName.trim();
        }
        if (topic != null && !topic.trim().isEmpty()) {
            this.topic = topic.trim();
        }
        if (status != null) {
            if (status == SlotStatus.BOOKED) {
                throw new IllegalArgumentException("BOOKED status can only be set through booking");
            }
            this.status = status;
        }
    }

    public void markBooked(String menteeId) {
        if (this.status != SlotStatus.AVAILABLE) {
            throw new IllegalStateException("Slot is not available for booking");
        }
        if (menteeId == null || menteeId.trim().isEmpty()) {
            throw new IllegalArgumentException("Mentee ID is required");
        }
        this.status = SlotStatus.BOOKED;
        this.bookedByMenteeId = menteeId.trim();
    }

    public void releaseSlot() {
        this.status = SlotStatus.AVAILABLE;
        this.bookedByMenteeId = null;
    }
}
