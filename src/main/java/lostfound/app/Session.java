package lostfound.app;

import lostfound.model.User;

public class Session {
    private static final Session INSTANCE = new Session();
    private User user;

    private Session() {}

    public static Session get() { return INSTANCE; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public void logout() { this.user = null; }
}