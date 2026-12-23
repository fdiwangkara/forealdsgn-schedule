package com.foreal.mentoring.validation;

import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringSlot;

import java.time.YearMonth;
import java.util.List;

public interface BookingValidationRule {

    void validate(
            Mentee mentee,
            MentoringSlot slot,
            List<Booking> existingBookings,
            YearMonth currentMonth
    );
}
