package com.foreal.mentoring.exception;

public class BookingValidationException extends MentoringException {

    public BookingValidationException(String message) {
        super(message, 400);
    }
}
