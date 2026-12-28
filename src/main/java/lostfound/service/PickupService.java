package lostfound.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import lostfound.app.Session;
import lostfound.dao.ClaimDao;
import lostfound.dao.NotificationDao;
import lostfound.dao.PickupSlotDao;
import lostfound.exception.AppException;
import lostfound.exception.PermissionDeniedException;
import lostfound.exception.ValidationException;
import lostfound.model.Claim;
import lostfound.model.ClaimStatus;
import lostfound.model.PickupSlot;
import lostfound.model.ReportStatus;
import lostfound.model.SlotStatus;

public class PickupService {
    private static final int MAX_SLOTS = 10;

    private final PickupSlotDao slotDao = new PickupSlotDao();
    private final ClaimDao claimDao = new ClaimDao();
    private final NotificationDao notificationDao = new NotificationDao();

    private int me() {
        return Session.get().getUser().getId();
    }

    public void offer(int claimId, List<LocalDateTime> times) {
        try {
            Claim c = loadClaim(claimId);
            requireFinder(c);
            if (c.getStatus() != ClaimStatus.APPROVED) {
                throw new ValidationException("Pickup times can only be set for an approved claim.");
            }
            if (times == null || times.isEmpty()) {
                throw new ValidationException("Add at least one pickup time.");
            }
            if (new HashSet<>(times).size() != times.size()) {
                throw new ValidationException("The same time was added twice.");
            }
            LocalDateTime now = LocalDateTime.now();
            for (LocalDateTime t : times) {
                if (!t.isAfter(now)) throw new ValidationException("Pickup times must be in the future.");
            }
            List<PickupSlot> existing = slotDao.findByClaim(claimId);
            int active = 0;
            for (PickupSlot s : existing) {
                if (s.getStatus() == SlotStatus.AVAILABLE || s.getStatus() == SlotStatus.BOOKED) active++;
                if (times.contains(s.getSlotStart())) {
                    throw new ValidationException("One of these times was already added for this claim.");
                }
            }
            if (active + times.size() > MAX_SLOTS) {
                throw new ValidationException("A claim can have at most " + MAX_SLOTS + " open pickup times.");
            }
            slotDao.insertAll(claimId, times);
            notify(c.getClaimantId(), "Pickup times are available for \"" + c.getFoundReportTitle() + "\". Book one.",
                    c);
        } catch (SQLException e) {
            throw new AppException("Could not save the pickup times. Please try again.");
        }
    }

    public List<PickupSlot> slotsFor(int claimId) {
        try {
            Claim c = loadClaim(claimId);
            if (c.getFinderId() != me() && c.getClaimantId() != me()) {
                throw new PermissionDeniedException("You cannot view these pickup times.");
            }
            return slotDao.findByClaim(claimId);
        } catch (SQLException e) {
            throw new AppException("Could not load the pickup times.");
        }
    }

    public void book(int slotId) {
        try {
            PickupSlot s = loadSlot(slotId);
            Claim c = loadClaim(s.getClaimId());
            if (c.getClaimantId() != me()) throw new PermissionDeniedException("This is not your claim.");
            if (c.getStatus() != ClaimStatus.APPROVED) {
                throw new ValidationException("Pickup can only be booked for an approved claim.");
            }
            if (!s.getStatus().canMoveTo(SlotStatus.BOOKED)) {
                throw new ValidationException("This time is no longer available.");
            }
            if (!s.getSlotStart().isAfter(LocalDateTime.now())) {
                throw new ValidationException("This time has already passed.");
            }
            if (!slotDao.book(slotId, c.getId())) {
                throw new ValidationException("You already booked a time, or this one was just taken.");
            }
            notify(c.getFinderId(), c.getClaimantName() + " booked a pickup for \"" + c.getFoundReportTitle() + "\".",
                    c);
        } catch (SQLException e) {
            throw new AppException("Could not book the pickup. Please try again.");
        }
    }

    public boolean markNoShow(int slotId) {
        try {
            PickupSlot s = loadSlot(slotId);
            Claim c = loadClaim(s.getClaimId());
            requireFinder(c);
            if (c.getStatus() != ClaimStatus.APPROVED) {
                throw new ValidationException("This claim is no longer waiting for a pickup.");
            }
            if (!s.getStatus().canMoveTo(SlotStatus.NO_SHOW)) {
                throw new ValidationException("Only a booked time can be marked as a no-show.");
            }
            if (s.getSlotStart().isAfter(LocalDateTime.now())) {
                throw new ValidationException("You can mark a no-show only after the pickup time has passed.");
            }
            int count = slotDao.markNoShow(slotId, c.getId());
            if (count < 0) throw new ValidationException("This pickup was not booked.");
            if (count >= 2) {
                claimDao.changeStatus(c, ClaimStatus.EXPIRED, me(), "Two missed pickups", ReportStatus.OPEN);
                slotDao.cancelOpenSlots(c.getId());
                notify(c.getClaimantId(), "Your claim on \"" + c.getFoundReportTitle()
                        + "\" expired after two missed pickups.", c);
                return true;
            }
            notify(c.getClaimantId(), "You missed the pickup for \"" + c.getFoundReportTitle()
                    + "\". You can book one more time.", c);
            return false;
        } catch (SQLException e) {
            throw new AppException("Could not update the pickup. Please try again.");
        }
    }

    public void cancelSlot(int slotId) {
        try {
            PickupSlot s = loadSlot(slotId);
            Claim c = loadClaim(s.getClaimId());
            requireFinder(c);
            if (!s.getStatus().canMoveTo(SlotStatus.CANCELLED)) {
                throw new ValidationException("This time cannot be cancelled.");
            }
            boolean wasBooked = s.getStatus() == SlotStatus.BOOKED;
            slotDao.setStatus(slotId, SlotStatus.CANCELLED);
            if (wasBooked) {
                notify(c.getClaimantId(), "Your pickup for \"" + c.getFoundReportTitle()
                        + "\" was cancelled by the finder. Book another time.", c);
            }
        } catch (SQLException e) {
            throw new AppException("Could not cancel the pickup time.");
        }
    }

    private Claim loadClaim(int claimId) throws SQLException {
        Claim c = claimDao.findById(claimId);
        if (c == null) throw new AppException("Claim not found.");
        return c;
    }

    private PickupSlot loadSlot(int slotId) throws SQLException {
        PickupSlot s = slotDao.findById(slotId);
        if (s == null) throw new AppException("Pickup time not found.");
        return s;
    }

    private void requireFinder(Claim c) {
        if (c.getFinderId() != me()) {
            throw new PermissionDeniedException("Only the finder of this item can do that.");
        }
    }

    private void notify(int userId, String message, Claim c) {
        try {
            notificationDao.insert(userId, "CLAIM_UPDATE", message, c.getFoundReportId(), c.getId());
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}