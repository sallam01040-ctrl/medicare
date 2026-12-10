package com.medicare;

import com.medicare.auth.PasswordResetMailDispatcher;
import com.medicare.user.User;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@TestConfiguration(proxyBeanMethods = false)
public class TestMailOutboxConfiguration {

    @Bean
    @Primary
    public CapturingPasswordResetMailDispatcher capturingPasswordResetMailDispatcher() {
        return new CapturingPasswordResetMailDispatcher();
    }

    public static class CapturingPasswordResetMailDispatcher implements PasswordResetMailDispatcher {
        private final Map<String, String> lastCodesByEmail = new ConcurrentHashMap<>();

        @Override
        public void dispatchResetCode(User user, String formattedResetCode, Instant expiresAt) {
            lastCodesByEmail.put(user.getEmail().toLowerCase(), formattedResetCode);
        }

        public String getLastCode(String email) {
            return lastCodesByEmail.get(email.toLowerCase());
        }

        public void clear() {
            lastCodesByEmail.clear();
        }
    }
}
