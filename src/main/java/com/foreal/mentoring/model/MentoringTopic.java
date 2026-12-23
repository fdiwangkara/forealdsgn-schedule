package com.foreal.mentoring.model;

public class MentoringTopic {

    private final String id;
    private final String classId;
    private int stepOrder;
    private String title;
    private String description;

    public MentoringTopic(String id, String classId, int stepOrder, String title, String description) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic ID is required");
        }
        if (classId == null || classId.trim().isEmpty()) {
            throw new IllegalArgumentException("Class ID is required");
        }
        if (stepOrder < 1) {
            throw new IllegalArgumentException("Step order must be at least 1");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Topic title is required");
        }
        this.id = id.trim();
        this.classId = classId.trim();
        this.stepOrder = stepOrder;
        this.title = title.trim();
        this.description = description != null ? description.trim() : "";
    }

    public String getId() {
        return id;
    }

    public String getClassId() {
        return classId;
    }

    public int getStepOrder() {
        return stepOrder;
    }

    public void setStepOrder(int stepOrder) {
        if (stepOrder < 1) {
            throw new IllegalArgumentException("Step order must be at least 1");
        }
        this.stepOrder = stepOrder;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public void updateDetails(String title, String description) {
        if (title != null && !title.trim().isEmpty()) {
            this.title = title.trim();
        }
        if (description != null) {
            this.description = description.trim();
        }
    }
}
