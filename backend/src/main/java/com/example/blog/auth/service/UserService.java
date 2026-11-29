package com.example.blog.auth.service;

import com.example.blog.auth.model.UserAccount;
import com.example.blog.auth.repository.UserRepository;
import com.example.blog.common.BadRequestException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserAccount createIfAbsent(String username, String rawPassword, String displayName, String role) {
        String key = normalize(username);
        return repository.findByUsername(key).orElseGet(() -> repository.save(new UserAccount(
                key, passwordEncoder.encode(rawPassword), displayName.trim(), normalizeRole(role), true)));
    }

    @Transactional
    public UserAccount configureBootstrap(String username, String rawPassword, String displayName, String role) {
        String key = normalize(username);
        String normalizedRole = normalizeRole(role);
        return repository.findByUsername(key)
                .map(existing -> {
                    return repository.updateProfile(new UserAccount(key, existing.getPasswordHash(), displayName.trim(), normalizedRole, true));
                })
                .orElseGet(() -> repository.save(new UserAccount(
                        key, passwordEncoder.encode(rawPassword), displayName.trim(), normalizedRole, true)));
    }

    public Optional<UserAccount> find(String username) {
        return repository.findByUsername(normalize(username));
    }

    public boolean matches(UserAccount user, String rawPassword) {
        return user != null && user.isEnabled() && passwordEncoder.matches(rawPassword, user.getPasswordHash());
    }

    @Transactional
    public void changePassword(String username, String currentPassword, String newPassword, String confirmation) {
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 12
                || newPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("新密码至少需要 12 个字符，且不能超过 72 个 UTF-8 字节");
        }
        if (!newPassword.equals(confirmation)) throw new BadRequestException("两次输入的新密码不一致");
        if (newPassword.equals(currentPassword)) throw new BadRequestException("新密码不能与当前密码相同");
        UserAccount user = find(username).filter(candidate -> matches(candidate, currentPassword))
                .orElseThrow(() -> new BadRequestException("当前密码不正确"));
        if (!repository.updatePassword(user.getUsername(), user.getPasswordHash(), passwordEncoder.encode(newPassword))) {
            throw new BadRequestException("密码已发生变化，请重新登录后再试");
        }
    }

    @Transactional
    public void disableIfPresent(String username) {
        repository.disableByUsername(normalize(username));
    }

    private String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeRole(String role) {
        String normalized = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        return normalized.startsWith("ROLE_") ? normalized.substring(5) : normalized;
    }
}
