package com.foreal.mentoring.service;

import com.foreal.mentoring.exception.BookingValidationException;
import com.foreal.mentoring.exception.ResourceNotFoundException;
import com.foreal.mentoring.exception.UnauthorizedActionException;
import com.foreal.mentoring.model.Account;
import com.foreal.mentoring.model.Admin;
import com.foreal.mentoring.model.Booking;
import com.foreal.mentoring.model.BookingStatus;
import com.foreal.mentoring.model.Mentee;
import com.foreal.mentoring.model.MentoringClass;
import com.foreal.mentoring.model.MentoringSlot;
import com.foreal.mentoring.model.MentoringTopic;
import com.foreal.mentoring.model.SlotStatus;
import com.foreal.mentoring.model.TokenGrantRecord;
import com.foreal.mentoring.validation.BookingValidationRule;
import com.foreal.mentoring.validation.MenteeLoggedInRule;
import com.foreal.mentoring.validation.OneSessionPerDayCurrentMonthRule;
import com.foreal.mentoring.validation.SlotAvailableRule;
import com.foreal.mentoring.validation.SufficientTokenRule;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class MentoringService {

    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private final Map<String, MentoringClass> classes = new LinkedHashMap<>();
    private final Map<String, MentoringSlot> slots = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();
    private final List<MentoringTopic> curriculumTopics = new ArrayList<>();
    private final List<TokenGrantRecord> tokenGrantHistory = new ArrayList<>();
    private final List<BookingValidationRule> bookingValidationRules;
    private final Clock clock;

    private final AtomicLong accountSeq = new AtomicLong(1);
    private final AtomicLong classSeq = new AtomicLong(1);
    private final AtomicLong slotSeq = new AtomicLong(1);
    private final AtomicLong bookingSeq = new AtomicLong(1);
    private final AtomicLong topicSeq = new AtomicLong(1);
    private final AtomicLong tokenGrantSeq = new AtomicLong(1);

    public MentoringService() {
        this(Clock.systemDefaultZone());
    }

    public MentoringService(Clock clock) {
        this.clock = clock;
        this.bookingValidationRules = List.of(
                new MenteeLoggedInRule(),
                new SlotAvailableRule(),
                new SufficientTokenRule(),
                new OneSessionPerDayCurrentMonthRule()
        );
    }

    public synchronized Admin registerAdmin(String username, String fullName, String email, String division) {
        return registerAdmin(username, fullName, email, division, "admin123");
    }

    public synchronized Admin registerAdmin(String username, String fullName, String email, String division, String password) {
        ensureUniqueUsername(username);
        String id = "ADM-" + accountSeq.getAndIncrement();
        Admin admin = new Admin(id, username, password, fullName, email, division);
        accounts.put(id, admin);
        return admin;
    }

    public synchronized Mentee registerMentee(String username, String fullName, String email, String whatsappNumber) {
        return registerMentee(username, fullName, email, whatsappNumber, "foreal123");
    }

    public synchronized Mentee registerMentee(String username, String fullName, String email, String whatsappNumber, String password) {
        ensureUniqueUsername(username);
        String id = "MNT-" + accountSeq.getAndIncrement();
        Mentee mentee = new Mentee(id, username, password, fullName, email, whatsappNumber);
        accounts.put(id, mentee);
        return mentee;
    }

    public synchronized Admin createAdminAccount(
            String adminId,
            String username,
            String fullName,
            String email,
            String division,
            String password
    ) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        return registerAdmin(username, fullName, email, division, password);
    }

    public synchronized Mentee createMenteeAccount(
            String adminId,
            String username,
            String fullName,
            String email,
            String whatsappNumber,
            String password
    ) {
        requireLoggedInAdmin(adminId, "GRANT_MONTHLY_TOKENS");
        return registerMentee(username, fullName, email, whatsappNumber, password);
    }

    public synchronized Account authenticate(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new BookingValidationException("Username is required");
        }
        if (password == null || password.isEmpty()) {
            throw new BookingValidationException("Password is required");
        }
        String normalized = username.trim();
        Account account = accounts.values().stream()
                .filter(acc -> acc.getUsername().equalsIgnoreCase(normalized))
                .findFirst()
                .orElseThrow(() -> new UnauthorizedActionException("Invalid username or password"));
        if (!account.verifyPassword(password)) {
            throw new UnauthorizedActionException("Invalid username or password");
        }
        account.login();
        return account;
    }

    public synchronized Account login(String accountId) {
        Account account = requireAccount(accountId);
        account.login();
        return account;
    }

    public synchronized Account logout(String accountId) {
        Account account = requireAccount(accountId);
        account.logout();
        return account;
    }

    public synchronized Account getAccount(String accountId) {
        return requireAccount(accountId);
    }

    public synchronized List<Account> getAllAccounts() {
        return Collections.unmodifiableList(new ArrayList<>(accounts.values()));
    }

    public synchronized MentoringClass createClass(String adminId, String name, String description, String defaultMentor) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        String classId = "CLS-" + classSeq.getAndIncrement();
        MentoringClass mentoringClass = new MentoringClass(classId, name, description, defaultMentor);
        classes.put(classId, mentoringClass);
        return mentoringClass;
    }

    public synchronized MentoringClass updateClass(
            String adminId,
            String classId,
            String name,
            String description,
            String defaultMentor,
            Boolean active
    ) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringClass mentoringClass = requireClass(classId);
        mentoringClass.updateDetails(name, description, defaultMentor, active);
        return mentoringClass;
    }

    public synchronized void deleteClass(String adminId, String classId) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        requireClass(classId);
        boolean hasBookedSlot = slots.values().stream()
                .anyMatch(s -> s.getClassId().equals(classId) && s.getStatus() == SlotStatus.BOOKED);
        if (hasBookedSlot) {
            throw new BookingValidationException("Cannot delete a class that has booked sessions");
        }
        slots.values().removeIf(s -> s.getClassId().equals(classId));
        curriculumTopics.removeIf(t -> t.getClassId().equals(classId));
        classes.remove(classId);
    }

    public synchronized List<MentoringClass> getAllClasses() {
        return Collections.unmodifiableList(new ArrayList<>(classes.values()));
    }

    public synchronized List<MentoringClass> getActiveClasses() {
        return classes.values().stream()
                .filter(MentoringClass::isActive)
                .toList();
    }

    public synchronized MentoringSlot createSlot(
            String adminId,
            String classId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String mentorName,
            String topic
    ) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringClass mentoringClass = requireClass(classId);
        if (date == null || startTime == null || endTime == null) {
            throw new BookingValidationException("Session date, start time, and end time are required");
        }
        if (!LocalDateTime.of(date, startTime).isAfter(LocalDateTime.now(clock))) {
            throw new BookingValidationException("Schedule date and start time must be in the future");
        }
        String resolvedMentor = (mentorName == null || mentorName.trim().isEmpty())
                ? mentoringClass.getDefaultMentor()
                : mentorName.trim();
        boolean overlaps = slots.values().stream()
                .filter(existing -> existing.getDate().equals(date))
                .filter(existing -> existing.getClassId().equals(mentoringClass.getId())
                        || existing.getMentorName().equalsIgnoreCase(resolvedMentor))
                .anyMatch(existing -> startTime.isBefore(existing.getEndTime())
                        && endTime.isAfter(existing.getStartTime()));
        if (overlaps) {
            throw new BookingValidationException(
                    "Schedule conflict: a slot already exists on " + date + " overlapping " + startTime + " - " + endTime
            );
        }
        String resolvedTopic = (topic == null || topic.trim().isEmpty())
                ? "Available Session"
                : topic;
        String slotId = "SLT-" + slotSeq.getAndIncrement();
        MentoringSlot slot = new MentoringSlot(
                slotId,
                mentoringClass.getId(),
                date,
                startTime,
                endTime,
                resolvedMentor,
                resolvedTopic
        );
        slots.put(slotId, slot);
        return slot;
    }

    public synchronized MentoringSlot updateSlot(
            String adminId,
            String slotId,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String mentorName,
            String topic,
            SlotStatus status
    ) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringSlot slot = requireSlot(slotId);
        try {
            slot.updateDetails(date, startTime, endTime, mentorName, topic, status);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new BookingValidationException(e.getMessage());
        }
        return slot;
    }

    public synchronized void deleteSlot(String adminId, String slotId) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringSlot slot = requireSlot(slotId);
        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new BookingValidationException("Booked slot cannot be deleted");
        }
        slots.remove(slotId);
    }

    public synchronized List<MentoringSlot> getAllSlots(String adminId) {
        requireLoggedInAdmin(adminId, "VIEW_ALL_SLOTS");
        return slots.values().stream()
                .sorted(Comparator.comparing(MentoringSlot::getDate).thenComparing(MentoringSlot::getStartTime))
                .toList();
    }

    public synchronized TokenGrantRecord grantMonthlyTokens(
            String adminId,
            String menteeId,
            String classId,
            int amount,
            String whatsappProofNote
    ) {
        return grantMonthlyTokens(adminId, menteeId, classId, amount, YearMonth.now(clock), whatsappProofNote);
    }

    public synchronized TokenGrantRecord grantMonthlyTokens(
            String adminId,
            String menteeId,
            String classId,
            int amount,
            YearMonth targetMonth,
            String whatsappProofNote
    ) {
        Admin admin = requireLoggedInAdmin(adminId, "GRANT_MONTHLY_TOKENS");
        Account target = requireAccount(menteeId);
        if (!(target instanceof Mentee mentee)) {
            throw new BookingValidationException("Tokens can only be granted to a MENTEE account");
        }
        if (!mentee.isLoggedIn()) {
            throw new BookingValidationException(
                    "Mentee account (" + mentee.getId() + ") must be signed in before receiving tokens"
            );
        }
        MentoringClass mentoringClass = requireClass(classId);
        if (targetMonth == null) {
            throw new BookingValidationException("Target month (YYYY-MM) is required");
        }
        if (whatsappProofNote == null || whatsappProofNote.trim().isEmpty()) {
            throw new BookingValidationException("WhatsApp transfer verification note is required");
        }
        if (amount <= 0) {
            throw new BookingValidationException("Token amount must be greater than 0");
        }

        mentee.grantMonthlyTokens(mentoringClass.getId(), amount, targetMonth);

        TokenGrantRecord record = new TokenGrantRecord(
                "TKN-" + tokenGrantSeq.getAndIncrement(),
                admin.getId(),
                mentee.getId(),
                mentoringClass.getId(),
                mentoringClass.getName(),
                amount,
                targetMonth,
                whatsappProofNote.trim(),
                LocalDateTime.now(clock)
        );
        tokenGrantHistory.add(record);
        return record;
    }

    public synchronized List<TokenGrantRecord> getTokenGrantHistory(String adminId) {
        requireLoggedInAdmin(adminId, "GRANT_MONTHLY_TOKENS");
        return Collections.unmodifiableList(new ArrayList<>(tokenGrantHistory));
    }

    public synchronized MentoringTopic addTopic(String adminId, String classId, String title, String description) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        requireClass(classId);
        String topicId = "TOP-" + topicSeq.getAndIncrement();
        int nextOrder = (int) curriculumTopics.stream()
                .filter(t -> t.getClassId().equals(classId))
                .count() + 1;
        MentoringTopic topic = new MentoringTopic(topicId, classId, nextOrder, title, description);
        curriculumTopics.add(topic);
        return topic;
    }

    public synchronized MentoringTopic updateTopic(
            String adminId,
            String topicId,
            String title,
            String description,
            String direction
    ) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringTopic topic = findTopicById(topicId);
        topic.updateDetails(title, description);

        List<MentoringTopic> classTopics = new ArrayList<>(getTopicsByClass(topic.getClassId()));
        int classIdx = classTopics.indexOf(topic);
        if ("UP".equalsIgnoreCase(direction) && classIdx > 0) {
            swapStepOrders(topic, classTopics.get(classIdx - 1));
        } else if ("DOWN".equalsIgnoreCase(direction) && classIdx < classTopics.size() - 1) {
            swapStepOrders(topic, classTopics.get(classIdx + 1));
        }
        return topic;
    }

    public synchronized void deleteTopic(String adminId, String topicId) {
        requireLoggedInAdmin(adminId, "MANAGE_SLOTS");
        MentoringTopic topic = findTopicById(topicId);
        String classId = topic.getClassId();
        curriculumTopics.remove(topic);
        reindexClassTopics(classId);
    }

    public synchronized List<MentoringTopic> getTopicsByClass(String classId) {
        if (classId == null || classId.trim().isEmpty()) {
            return Collections.unmodifiableList(new ArrayList<>(curriculumTopics));
        }
        return curriculumTopics.stream()
                .filter(t -> t.getClassId().equals(classId.trim()))
                .sorted(Comparator.comparingInt(MentoringTopic::getStepOrder))
                .toList();
    }

    public synchronized MentoringTopic getNextTopicForMentee(String menteeId, String classId) {
        Mentee mentee = requireMenteeAccount(menteeId);
        List<MentoringTopic> classTopics = getTopicsByClass(classId);
        if (classTopics.isEmpty()) {
            return null;
        }
        int stepIdx = countConfirmedBookings(mentee.getId(), classId);
        if (stepIdx >= classTopics.size()) {
            return null;
        }
        return classTopics.get(stepIdx);
    }

    public synchronized int getConfirmedBookingCount(String menteeId, String classId) {
        Mentee mentee = requireMenteeAccount(menteeId);
        return countConfirmedBookings(mentee.getId(), classId);
    }

    public synchronized List<MentoringSlot> getAvailableSlots(String menteeId) {
        return getAvailableSlots(menteeId, null);
    }

    public synchronized List<MentoringSlot> getAvailableSlots(String menteeId, String classId) {
        requireLoggedInMentee(menteeId, "VIEW_AVAILABLE_SLOTS");
        LocalDateTime now = LocalDateTime.now(clock);
        return slots.values().stream()
                .filter(slot -> slot.getStatus() == SlotStatus.AVAILABLE)
                .filter(slot -> LocalDateTime.of(slot.getDate(), slot.getStartTime()).isAfter(now))
                .filter(slot -> {
                    MentoringClass cls = classes.get(slot.getClassId());
                    return cls != null && cls.isActive();
                })
                .filter(slot -> classId == null || classId.isBlank() || slot.getClassId().equals(classId.trim()))
                .sorted(Comparator.comparing(MentoringSlot::getDate).thenComparing(MentoringSlot::getStartTime))
                .toList();
    }

    public synchronized Booking bookSlot(String menteeId, String slotId) {
        Mentee mentee = requireMenteeAccount(menteeId);
        if (!mentee.hasPermission("BOOK_SESSION")) {
            throw new UnauthorizedActionException("Account does not have permission to book sessions");
        }
        MentoringSlot slot = requireSlot(slotId);
        if (!LocalDateTime.of(slot.getDate(), slot.getStartTime()).isAfter(LocalDateTime.now(clock))) {
            throw new BookingValidationException("This schedule slot has already passed");
        }
        MentoringClass mentoringClass = requireClass(slot.getClassId());
        if (!mentoringClass.isActive()) {
            throw new BookingValidationException("This class is currently paused");
        }

        YearMonth currentMonth = YearMonth.now(clock);
        YearMonth slotMonth = YearMonth.from(slot.getDate());
        List<Booking> currentBookings = new ArrayList<>(bookings.values());

        for (BookingValidationRule rule : bookingValidationRules) {
            rule.validate(mentee, slot, currentBookings, currentMonth);
        }

        String assignedTopic = slot.getTopic();
        int stepOrder = 0;
        List<MentoringTopic> classTopics = getTopicsByClass(mentoringClass.getId());
        if (!classTopics.isEmpty()) {
            int stepIdx = countConfirmedBookings(mentee.getId(), mentoringClass.getId());
            if (stepIdx >= classTopics.size()) {
                throw new BookingValidationException(
                        "All " + classTopics.size() + " topic steps for " + mentoringClass.getName() + " have been booked."
                );
            }
            MentoringTopic nextTopic = classTopics.get(stepIdx);
            stepOrder = nextTopic.getStepOrder();
            assignedTopic = nextTopic.getTitle();
        }

        mentee.consumeOneToken(mentoringClass.getId(), slotMonth);
        slot.markBooked(mentee.getId());

        String bookingId = "BKG-" + bookingSeq.getAndIncrement();
        Booking booking = new Booking(
                bookingId,
                mentee.getId(),
                slot.getId(),
                mentoringClass.getId(),
                mentoringClass.getName(),
                slot.getDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getMentorName(),
                assignedTopic,
                stepOrder,
                LocalDateTime.now(clock)
        );
        bookings.put(bookingId, booking);
        return booking;
    }

    public synchronized List<Booking> getMenteeBookings(String menteeId) {
        Mentee mentee = requireLoggedInMentee(menteeId, "VIEW_OWN_BOOKINGS");
        return bookings.values().stream()
                .filter(b -> b.getMenteeId().equals(mentee.getId()))
                .sorted(Comparator.comparing(Booking::getSessionDate).thenComparing(Booking::getStartTime))
                .toList();
    }

    public synchronized Booking cancelBooking(String menteeId, String bookingId) {
        Mentee mentee = requireLoggedInMentee(menteeId, "BOOK_SESSION");
        Booking booking = bookings.get(bookingId);
        if (booking == null) {
            throw new ResourceNotFoundException("Booking not found: " + bookingId);
        }
        if (!booking.getMenteeId().equals(mentee.getId())) {
            throw new UnauthorizedActionException("Mentee can only cancel their own bookings");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingValidationException("Booking is already cancelled");
        }

        booking.cancel();
        MentoringSlot slot = slots.get(booking.getSlotId());
        if (slot != null) {
            slot.releaseSlot();
        }
        mentee.refundOneToken(booking.getClassId(), YearMonth.from(booking.getSessionDate()));
        return booking;
    }

    public MentoringClass findClassOrNull(String classId) {
        return classes.get(classId);
    }

    private void ensureUniqueUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new BookingValidationException("Username is required");
        }
        String normalized = username.trim();
        boolean exists = accounts.values().stream()
                .anyMatch(acc -> acc.getUsername().equalsIgnoreCase(normalized));
        if (exists) {
            throw new BookingValidationException("Username already taken: " + normalized);
        }
    }

    private Account requireAccount(String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) {
            throw new BookingValidationException("Account ID is required");
        }
        Account account = accounts.get(accountId.trim());
        if (account == null) {
            throw new ResourceNotFoundException("Account not found: " + accountId);
        }
        return account;
    }

    private Admin requireLoggedInAdmin(String adminId, String permission) {
        Account account = requireAccount(adminId);
        if (!(account instanceof Admin admin)) {
            throw new UnauthorizedActionException("Access denied: Admin role required");
        }
        if (!admin.isLoggedIn()) {
            throw new UnauthorizedActionException("Admin must be signed in first");
        }
        if (!admin.hasPermission(permission)) {
            throw new UnauthorizedActionException("Admin lacks permission: " + permission);
        }
        return admin;
    }

    private Mentee requireMenteeAccount(String menteeId) {
        Account account = requireAccount(menteeId);
        if (!(account instanceof Mentee mentee)) {
            throw new UnauthorizedActionException("Access denied: Mentee role required");
        }
        return mentee;
    }

    private Mentee requireLoggedInMentee(String menteeId, String permission) {
        Mentee mentee = requireMenteeAccount(menteeId);
        if (!mentee.isLoggedIn()) {
            throw new UnauthorizedActionException("Mentee must be signed in first");
        }
        if (!mentee.hasPermission(permission)) {
            throw new UnauthorizedActionException("Mentee lacks permission: " + permission);
        }
        return mentee;
    }

    private MentoringClass requireClass(String classId) {
        if (classId == null || classId.trim().isEmpty()) {
            throw new BookingValidationException("Class ID is required");
        }
        MentoringClass mentoringClass = classes.get(classId.trim());
        if (mentoringClass == null) {
            throw new ResourceNotFoundException("Class not found: " + classId);
        }
        return mentoringClass;
    }

    private MentoringSlot requireSlot(String slotId) {
        if (slotId == null || slotId.trim().isEmpty()) {
            throw new BookingValidationException("Slot ID is required");
        }
        MentoringSlot slot = slots.get(slotId.trim());
        if (slot == null) {
            throw new ResourceNotFoundException("Schedule slot not found: " + slotId);
        }
        return slot;
    }

    private int countConfirmedBookings(String menteeId, String classId) {
        return (int) bookings.values().stream()
                .filter(b -> b.getMenteeId().equals(menteeId)
                        && b.getStatus() == BookingStatus.CONFIRMED
                        && (classId == null || classId.isBlank() || b.getClassId().equals(classId.trim())))
                .count();
    }

    private MentoringTopic findTopicById(String topicId) {
        if (topicId == null || topicId.trim().isEmpty()) {
            throw new BookingValidationException("Topic ID is required");
        }
        return curriculumTopics.stream()
                .filter(t -> t.getId().equals(topicId.trim()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + topicId));
    }

    private void swapStepOrders(MentoringTopic a, MentoringTopic b) {
        int orderA = a.getStepOrder();
        a.setStepOrder(b.getStepOrder());
        b.setStepOrder(orderA);
    }

    private void reindexClassTopics(String classId) {
        List<MentoringTopic> remaining = getTopicsByClass(classId);
        for (int i = 0; i < remaining.size(); i++) {
            remaining.get(i).setStepOrder(i + 1);
        }
    }
}
