package com.foreal.mentoring.model;

import java.time.LocalDateTime;
import java.time.YearMonth;

public class TokenGrantRecord {

    private final String id;
    private final String adminId;
    private final String menteeId;
    private final String classId;
    private final String className;
    private final int amount;
    private final YearMonth targetMonth;
    private final String whatsappProofNote;
    private final LocalDateTime grantedAt;

    public TokenGrantRecord(
            String id,
            String adminId,
            String menteeId,
            String classId,
            String className,
            int amount,
            YearMonth targetMonth,
            String whatsappProofNote,
            LocalDateTime grantedAt
    ) {
        this.id = id;
        this.adminId = adminId;
        this.menteeId = menteeId;
        this.classId = classId;
        this.className = className;
        this.amount = amount;
        this.targetMonth = targetMonth;
        this.whatsappProofNote = whatsappProofNote;
        this.grantedAt = grantedAt;
    }

    public String getId() {
        return id;
    }

    public String getAdminId() {
        return adminId;
    }

    public String getMenteeId() {
        return menteeId;
    }

    public String getClassId() {
        return classId;
    }

    public String getClassName() {
        return className;
    }

    public int getAmount() {
        return amount;
    }

    public YearMonth getTargetMonth() {
        return targetMonth;
    }

    public String getWhatsappProofNote() {
        return whatsappProofNote;
    }

    public LocalDateTime getGrantedAt() {
        return grantedAt;
    }
}
