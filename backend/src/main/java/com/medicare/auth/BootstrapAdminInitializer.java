package com.medicare.auth;

import com.medicare.common.audit.AuditAction;
import com.medicare.common.audit.AuditService;
import com.medicare.config.MedicareProperties;
import com.medicare.security.PasswordPolicy;
import com.medicare.user.Role;
import com.medicare.user.User;
import com.medicare.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Map;

@Component
@Order(10)
public class BootstrapAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MedicareProperties properties;
    private final AuditService auditService;
    private final Clock clock;

    public BootstrapAdminInitializer(UserRepository userRepository,
                                     PasswordEncoder passwordEncoder,
                                     MedicareProperties properties,
                                     AuditService auditService,
                                     Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.countByRole(Role.ADMIN) > 0) {
            return;
        }
        MedicareProperties.BootstrapAdmin bootstrap = properties.bootstrapAdmin();
        if (bootstrap == null || bootstrap.email() == null || bootstrap.email().isBlank()
                || bootstrap.password() == null || bootstrap.password().isBlank()) {
            return;
        }
        String email = bootstrap.email().trim().toLowerCase();
        if (!PasswordPolicy.isValid(bootstrap.password())) {
            throw new IllegalStateException("MEDICARE_BOOTSTRAP_ADMIN_PASSWORD does not meet PasswordPolicy");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User admin = new User(
                email,
                passwordEncoder.encode(bootstrap.password()),
                Role.ADMIN,
                "System Administrator",
                null,
                "en",
                clock.instant()
        );
        userRepository.save(admin);
        auditService.record(admin.getId(), Role.ADMIN.name(), AuditAction.BOOTSTRAP_ADMIN_CREATED,
                "user", admin.getId(), Map.of("email", email));
        log.info("Bootstrapped initial administrator account {}", email);
    }
}
