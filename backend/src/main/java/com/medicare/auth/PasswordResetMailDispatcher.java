package com.medicare.auth;

import com.medicare.user.User;

import java.time.Instant;

public interface PasswordResetMailDispatcher {
    void dispatchResetCode(User user, String formattedResetCode, Instant expiresAt);
}
