package com.foreal.mentoring.validation;

import com.foreal.mentoring.exception.BookingValidationException;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.BookingStatus;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringSlot;

import java.time.YearMonth;
import java.util.List;

public class OneSessionPerDayCurrentMonthRule implements BookingValidationRule {

    @Override
    public void validate(
            Mentee mentee,
            MentoringSlot slot,
            List<Booking> existingBookings,
            YearMonth currentMonth
    ) {
        YearMonth slotMonth = YearMonth.from(slot.getDate());
        boolean alreadyBookedSameDay = existingBookings.stream()
                .anyMatch(booking -> booking.getMenteeId().equals(mentee.getId())
                        && booking.getStatus() == BookingStatus.CONFIRMED
                        && booking.getSessionDate().equals(slot.getDate())
                        && YearMonth.from(booking.getSessionDate()).equals(slotMonth));

        if (alreadyBookedSameDay) {
            throw new BookingValidationException(
                    "Daily limit reached: 1 user can book at most 1 session per day in " + slotMonth + " (" + slot.getDate() + ")"
            );
        }
    }
}
