package com.foreal.mentoring.validation;

import com.foreal.mentoring.exception.UnauthorizedActionException;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringSlot;

import java.time.YearMonth;
import java.util.List;

public class MenteeLoggedInRule implements BookingValidationRule {

    @Override
    public void validate(
            Mentee mentee,
            MentoringSlot slot,
            List<Booking> existingBookings,
            YearMonth currentMonth
    ) {
        if (!mentee.isLoggedIn()) {
            throw new UnauthorizedActionException("Mentee must be signed in to book a session");
        }
    }
}
