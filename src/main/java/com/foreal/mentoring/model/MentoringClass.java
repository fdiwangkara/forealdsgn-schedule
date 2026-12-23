package com.foreal.mentoring.model;

public class MentoringClass {

    private final String id;
    private String name;
    private String description;
    private String defaultMentor;
    private boolean active;

    public MentoringClass(String id, String name, String description, String defaultMentor) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Class ID is required");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Class name is required");
        }
        if (defaultMentor == null || defaultMentor.trim().isEmpty()) {
            throw new IllegalArgumentException("Default mentor name is required");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.description = description != null ? description.trim() : "";
        this.defaultMentor = defaultMentor.trim();
        this.active = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getDefaultMentor() {
        return defaultMentor;
    }

    public boolean isActive() {
        return active;
    }

    public void updateDetails(String name, String description, String defaultMentor, Boolean active) {
        if (name != null && !name.trim().isEmpty()) {
            this.name = name.trim();
        }
        if (description != null) {
            this.description = description.trim();
        }
        if (defaultMentor != null && !defaultMentor.trim().isEmpty()) {
            this.defaultMentor = defaultMentor.trim();
        }
        if (active != null) {
            this.active = active;
        }
    }
}
