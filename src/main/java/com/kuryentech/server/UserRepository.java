package com.kuryentech.server;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class UserRepository {
    private final ConcurrentHashMap<String, User> users = new ConcurrentHashMap<>();

    public User findByEmail(String email) {
        return users.get(email);
    }

    public void save(User user) {
        users.put(user.getEmail(), user);
    }

    public void update(User user) {
        users.replace(user.getEmail(), user);
    }

    public List<User> getAll() {
        return new ArrayList<>(users.values());
    }
}