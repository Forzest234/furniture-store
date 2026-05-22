package com.example.furniturestore.services;

import com.example.furniturestore.models.User;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class AuthService {
    private final DatabaseService databaseService;

    public AuthService() {
        this.databaseService = DatabaseService.getInstance();
    }

    public User login(String email, String password) throws SQLException {
        List<User> users = databaseService.selectWithFilter("users", "email=eq." + email, User.class);

        System.out.println("Login attempt for email: " + email);
        System.out.println("Users found: " + (users != null ? users.size() : 0));

        if (users == null || users.isEmpty()) {
            return null;
        }

        User user = users.getFirst();

        if (BCrypt.checkpw(password, user.getPasswordHash())) {
            System.out.println("Password matches");
            return user;
        }

        System.out.println("Password does not match");
        return null;
    }

    public boolean register(String email, String username, String password) throws SQLException {
        return register(email, username, password, null);
    }

    public boolean register(String email, String username, String password, String phone) throws SQLException {
        List<User> existingUsers = databaseService.selectWithFilter("users", "email=eq." + email, User.class);

        System.out.println("Register attempt for email: " + email);
        System.out.println("Existing users: " + (existingUsers != null ? existingUsers.size() : 0));

        if (existingUsers != null && !existingUsers.isEmpty()) {
            System.out.println("User already exists");
            return false;
        }

        String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());

        String userId = UUID.randomUUID().toString();

        User newUser = new User();
        newUser.setId(userId);
        newUser.setEmail(email);
        newUser.setUsername(username);
        newUser.setPasswordHash(passwordHash);
        newUser.setRole("USER");
        newUser.setCreatedAt(String.valueOf(System.currentTimeMillis()));
        newUser.setPhone(phone != null && !phone.isEmpty() ? phone : null);
        newUser.setAddress(null);
        newUser.setFullName(null);

        try {
            User created = databaseService.insert("users", newUser, User.class);
            System.out.println("Insert result: " + (created != null ? "success" : "failed"));
            return created != null;
        } catch (Exception e) {
            System.err.println("Insert error: " + e.getMessage());
            return false;
        }
    }
}