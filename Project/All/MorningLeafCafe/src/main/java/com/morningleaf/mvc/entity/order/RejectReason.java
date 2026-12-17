package com.morningleaf.mvc.entity.order;

public enum RejectReason {

    OUT_OF_INGREDIENTS("Hết nguyên liệu", true),
    SLOT_FULL("Hết chỗ trong khung giờ", true),
    STORE_OVERLOADED("Quán quá tải", true),
    OUT_OF_AREA("Ngoài vùng giao", true),
    SUSPECTED_FAKE("Nghi đơn ảo", false),
    OTHER("Khác", true);

    private final String label;
    private final boolean eligibleForCompensationVoucher;

    RejectReason(String label, boolean eligibleForCompensationVoucher) {
        this.label = label;
        this.eligibleForCompensationVoucher = eligibleForCompensationVoucher;
    }

    public String getLabel() {
        return label;
    }

    public boolean isEligibleForCompensationVoucher() {
        return eligibleForCompensationVoucher;
    }

    /** Formats the saved reason string from a selected enum and optional extra note. */
    public String format(String note) {
        String trimmed = note == null ? "" : note.trim();
        if (this == OTHER) {
            return trimmed.isEmpty() ? label : label + ": " + trimmed;
        }
        return trimmed.isEmpty() ? label : label + " — " + trimmed;
    }

    /** Returns true when a saved rejection reason represents suspected fake order (no voucher). */
    public static boolean isSuspectedFakeReason(String reason) {
        if (reason == null) {
            return false;
        }
        String normalized = reason.trim().toLowerCase();
        return normalized.startsWith(SUSPECTED_FAKE.label.toLowerCase())
                || normalized.startsWith("rejected: " + SUSPECTED_FAKE.label.toLowerCase())
                || normalized.startsWith("bị từ chối: " + SUSPECTED_FAKE.label.toLowerCase());
    }
}
