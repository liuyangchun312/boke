package com.example.blog.auth.repository;

import com.example.blog.auth.model.UserAccount;

import java.util.Optional;

public interface UserRepository {
    Optional<UserAccount> findByUsername(String username);
    UserAccount save(UserAccount user);
    UserAccount updateProfile(UserAccount user);
    boolean updatePassword(String username, String expectedHash, String newHash);
    void disableByUsername(String username);
}
