package com.foreal.mentoring.validation;

import com.foreal.mentoring.exception.BookingValidationException;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringSlot;

import java.time.YearMonth;
import java.util.List;

public class SufficientTokenRule implements BookingValidationRule {

    @Override
    public void validate(
            Mentee mentee,
            MentoringSlot slot,
            List<Booking> existingBookings,
            YearMonth currentMonth
    ) {
        YearMonth slotMonth = YearMonth.from(slot.getDate());
        if (!mentee.hasAvailableTokenFor(slot.getClassId(), slotMonth)) {
            throw new BookingValidationException(
                    "No active tokens for this class in " + slotMonth + ". Please purchase tokens for this exact class and month via WhatsApp."
            );
        }
    }
}
