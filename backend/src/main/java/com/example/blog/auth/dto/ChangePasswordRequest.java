package com.example.blog.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 1024) String currentPassword,
        @NotBlank @Size(min = 12, max = 72, message = "新密码需要 12–72 个字符") String newPassword,
        @NotBlank @Size(max = 72) String confirmPassword) {
}
