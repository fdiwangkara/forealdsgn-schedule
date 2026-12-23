package com.foreal.mentoring.exception;

public class UnauthorizedActionException extends MentoringException {

    public UnauthorizedActionException(String message) {
        super(message, 403);
    }
}
