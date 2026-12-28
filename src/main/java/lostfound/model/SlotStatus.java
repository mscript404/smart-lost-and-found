package lostfound.model;

public enum SlotStatus {
    AVAILABLE, BOOKED, COMPLETED, NO_SHOW, CANCELLED;

    public boolean canMoveTo(SlotStatus next) {
        switch (this) {
            case AVAILABLE:
                return next == BOOKED || next == CANCELLED;
            case BOOKED:
                return next == COMPLETED || next == NO_SHOW || next == CANCELLED;
            default:
                return false;
        }
    }
}