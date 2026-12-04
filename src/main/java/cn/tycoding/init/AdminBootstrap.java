package cn.tycoding.init;

import cn.tycoding.entity.User;
import cn.tycoding.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AdminBootstrap {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    public ApplicationRunner initialAdmin(UserService users,
                                          @Value("${INITIAL_ADMIN_PASSWORD:}") String initialPassword) {
        return args -> {
            List<User> admins = users.findByRole(1);
            if (admins != null && !admins.isEmpty()) {
                return;
            }
            if (users.findByName("admin") != null) {
                log.warn("No administrator role exists, but the admin username is taken; assign a role manually.");
                return;
            }
            if (initialPassword == null || initialPassword.length() < 12) {
                log.warn("No administrator exists. Set INITIAL_ADMIN_PASSWORD (at least 12 characters) before first login.");
                return;
            }
            User admin = new User("admin", initialPassword);
            admin.setRole(1);
            admin.setStatus(1);
            users.create(admin);
            log.info("Initial administrator account created.");
        };
    }
}
