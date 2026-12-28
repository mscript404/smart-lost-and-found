package lostfound.service;

import java.sql.SQLException;
import java.util.Optional;
import lostfound.app.Session;
import lostfound.dao.UserDao;
import lostfound.exception.AppException;
import lostfound.exception.ValidationException;
import lostfound.model.User;
import lostfound.util.PasswordHasher;

public class AuthService {
    private final UserDao userDao = new UserDao();

    public User login(String username, String password) {
        try {
            Optional<User> found = userDao.findByUsername(username.trim());
            if (found.isEmpty() || !PasswordHasher.check(password, found.get().getPasswordHash())) {
                throw new AppException("Wrong username or password.");
            }
            Session.get().setUser(found.get());
            return found.get();
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }
    public void register(String username, String email, String password) {
        username = username.trim();
        email = email.trim();

        //Username and Email rules
        if (username.length() < 3) throw new ValidationException("Username must be at least 3 characters.");
        if (!email.contains("@") || email.length() < 5) throw new ValidationException("Enter a valid email.");

        //password rules
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new ValidationException("Password must contain at least one uppercase letter.");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new ValidationException("Password must contain at least one lowercase letter.");
        }
        if (!password.matches(".*\\d.*")) {
            throw new ValidationException("Password must contain at least one number.");
        }
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) {
            throw new ValidationException("Password must contain at least one special character (!@#$%^&*).");
        } 

        try {
            if (userDao.exists(username, email)) {
                throw new ValidationException("Username or email is already used.");
            }
            userDao.insert(username, email, PasswordHasher.hash(password), User.ROLE_USER);
        } catch (SQLException e) {
            throw new AppException("Database error. Please try again.");
        }
    }
}