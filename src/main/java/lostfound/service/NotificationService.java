package lostfound.service;

import java.sql.SQLException;
import java.util.List;
import lostfound.app.Session;
import lostfound.dao.NotificationDao;
import lostfound.exception.AppException;
import lostfound.model.Notification;

public class NotificationService {
    private final NotificationDao dao = new NotificationDao();

    private int me() {
        return Session.get().getUser().getId();
    }

    public List<Notification> list() {
        try {
            return dao.findByUser(me());
        } catch (SQLException e) {
            throw new AppException("Could not load notifications.");
        }
    }

    public int unreadCount() {
        try {
            return dao.countUnread(me());
        } catch (SQLException e) {
            throw new AppException("Could not load notifications.");
        }
    }

    public void markRead(int notificationId) {
        try {
            dao.markRead(notificationId, me());
        } catch (SQLException e) {
            throw new AppException("Could not update the notification.");
        }
    }

    public void markAllRead() {
        try {
            dao.markAllRead(me());
        } catch (SQLException e) {
            throw new AppException("Could not update the notifications.");
        }
    }
}