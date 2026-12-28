package lostfound.model;

public enum ClaimStatus {
    PENDING, UNDER_REVIEW, APPROVED, REJECTED, RETURNED, WITHDRAWN, ESCALATED, EXPIRED;

    public boolean canMoveTo(ClaimStatus next) {
        switch (this) {
            case PENDING:
                return next == UNDER_REVIEW || next == REJECTED || next == WITHDRAWN || next == ESCALATED;
            case UNDER_REVIEW:
                return next == APPROVED || next == REJECTED || next == WITHDRAWN || next == ESCALATED;
            case ESCALATED:
                return next == APPROVED || next == REJECTED;
            case APPROVED:
                return next == RETURNED || next == EXPIRED || next == WITHDRAWN;
            case REJECTED:
                return next == ESCALATED;   // the one allowed appeal (comes later)
                
            default:
                return false;               // RETURNED, WITHDRAWN, EXPIRED are final
        }
    }
}