package lostfound.model;

public enum ReportStatus {
    OPEN, CLAIMED, RETURNED, RESOLVED, EXPIRED, CLOSED;

    // the changes an owner may make by hand; CLAIMED, RETURNED and EXPIRED
    // are set by the claim flow and the scheduled checks
    public boolean canMoveTo(ReportStatus next) {
        switch (this) {
            case OPEN:
                return next == RESOLVED || next == CLOSED;
            case EXPIRED:
                return next == CLOSED;
            default:
                return false;
        }
    }
}

// Using an enum means a typo like "Opne" fails at compile time
// In the database the status is stored as text, so the DAO converts with .name() going in and ReportStatus.valueOf(...) coming out