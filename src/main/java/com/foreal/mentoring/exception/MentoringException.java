package com.foreal.mentoring.exception;

public abstract class MentoringException extends RuntimeException {

    private final int httpStatus;

    protected MentoringException(String message, int httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
