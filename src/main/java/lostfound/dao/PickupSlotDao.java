package lostfound.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lostfound.model.PickupSlot;
import lostfound.model.SlotStatus;

public class PickupSlotDao {

    public void insertAll(int claimId, List<LocalDateTime> times) throws SQLException {
        String sql = "INSERT INTO pickup_slots (claim_id, slot_start) VALUES (?,?)";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (LocalDateTime t : times) {
                    ps.setInt(1, claimId);
                    ps.setTimestamp(2, Timestamp.valueOf(t));
                    ps.addBatch();
                }
                ps.executeBatch();
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public List<PickupSlot> findByClaim(int claimId) throws SQLException {
        String sql = "SELECT slot_id, claim_id, slot_start, status, created_at "
                + "FROM pickup_slots WHERE claim_id = ? ORDER BY slot_start";
        List<PickupSlot> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public PickupSlot findById(int slotId) throws SQLException {
        String sql = "SELECT slot_id, claim_id, slot_start, status, created_at "
                + "FROM pickup_slots WHERE slot_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, slotId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

   public boolean book(int slotId, int claimId) throws SQLException {
    try (Connection con = DBConnection.getConnection()) {
        // 1. Start a transaction. We want this to be "all or nothing".
        con.setAutoCommit(false);
        try {
            // 2. Check if this claim ALREADY has a booked slot.
            // "FOR UPDATE" puts a lock on the rows matching this claim_id.
            // If another user tries to book a slot for this exact claim at the same time, 
            // their database thread will PAUSE and wait right here until our transaction finishes.
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT COUNT(*) FROM pickup_slots WHERE claim_id = ? AND status = 'BOOKED' FOR UPDATE")) {
                ps.setInt(1, claimId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    // If count > 0, they already have a booked slot. 
                    // Undo the transaction (release the lock) and return false.
                    if (rs.getInt(1) > 0) {
                        con.rollback();
                        return false;
                    }
                }
            }
            
            // 3. If we get here, they don't have a slot yet. Try to book THIS specific slot.
            // We add "AND status = 'AVAILABLE'" as a final safety check.
            int rows;
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE pickup_slots SET status = 'BOOKED' "
                    + "WHERE slot_id = ? AND claim_id = ? AND status = 'AVAILABLE'")) {
                ps.setInt(1, slotId);
                ps.setInt(2, claimId);
                rows = ps.executeUpdate();
            }
            
            // 4. Save the changes
            con.commit();
            
            // 5. If rows == 1, the update succeeded (the slot was available and is now booked).
            // If rows == 0, the update failed (maybe someone else grabbed the slot 1 millisecond ago).
            return rows == 1;
            
        } catch (SQLException e) {
            // If anything crashes, undo everything.
            con.rollback();
            throw e;
        }
    }
}

public void setStatus(int slotId, SlotStatus status) throws SQLException {
    // Simple, single-query update. No transaction needed because it's one atomic action.
    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement("UPDATE pickup_slots SET status = ? WHERE slot_id = ?")) {
        ps.setString(1, status.name());
        ps.setInt(2, slotId);
        ps.executeUpdate();
    }
}

    public int markNoShow(int slotId, int claimId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int rows;
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE pickup_slots SET status = 'NO_SHOW' WHERE slot_id = ? AND status = 'BOOKED'")) {
                    ps.setInt(1, slotId);
                    rows = ps.executeUpdate();
                }
                if (rows != 1) {
                    con.rollback();
                    return -1;
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE claims SET no_show_count = no_show_count + 1 WHERE claim_id = ?")) {
                    ps.setInt(1, claimId);
                    ps.executeUpdate();
                }
                int count;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT no_show_count FROM claims WHERE claim_id = ?")) {
                    ps.setInt(1, claimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        count = rs.getInt(1);
                    }
                }
                con.commit();
                return count;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void cancelOpenSlots(int claimId) throws SQLException {
        String sql = "UPDATE pickup_slots SET status = 'CANCELLED' "
                + "WHERE claim_id = ? AND status IN ('AVAILABLE','BOOKED')";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            ps.executeUpdate();
        }
    }

    private PickupSlot map(ResultSet rs) throws SQLException {
        PickupSlot s = new PickupSlot();
        s.setId(rs.getInt("slot_id"));
        s.setClaimId(rs.getInt("claim_id"));
        s.setSlotStart(rs.getTimestamp("slot_start").toLocalDateTime());
        s.setStatus(SlotStatus.valueOf(rs.getString("status")));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) s.setCreatedAt(created.toLocalDateTime());
        return s;
    }
}