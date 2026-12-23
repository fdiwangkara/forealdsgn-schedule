package com.foreal.mentoring.validation;

import com.foreal.mentoring.exception.BookingValidationException;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringSlot;
import com.foreal.mentoring.model.SlotStatus;

import java.time.YearMonth;
import java.util.List;

public class SlotAvailableRule implements BookingValidationRule {

    @Override
    public void validate(
            Mentee mentee,
            MentoringSlot slot,
            List<Booking> existingBookings,
            YearMonth currentMonth
    ) {
        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new BookingValidationException("Schedule slot " + slot.getId() + " is not available (" + slot.getStatus() + ")");
        }
    }
}
