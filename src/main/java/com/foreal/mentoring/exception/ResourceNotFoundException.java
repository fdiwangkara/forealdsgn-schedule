package com.foreal.mentoring.exception;

public class ResourceNotFoundException extends MentoringException {

    public ResourceNotFoundException(String message) {
        super(message, 404);
    }
}
