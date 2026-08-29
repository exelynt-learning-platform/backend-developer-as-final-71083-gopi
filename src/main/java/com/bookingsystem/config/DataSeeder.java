package com.bookingsystem.config;

import com.bookingsystem.entity.Resource;
import com.bookingsystem.entity.ResourceType;
import com.bookingsystem.entity.Role;
import com.bookingsystem.entity.User;
import com.bookingsystem.repository.ResourceRepository;
import com.bookingsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.admin-username:admin}")
    private String adminUsername;

    @Value("${app.seed.admin-password:Admin@123}")
    private String adminPassword;

    @Value("${app.seed.user-username:user}")
    private String userUsername;

    @Value("${app.seed.user-password:User@123}")
    private String userPassword;

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        seedUsers();
        seedResources();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername(adminUsername)) {
            User admin = User.builder()
                    .username(adminUsername)
                    .password(passwordEncoder.encode(adminPassword))
                    .fullName("System Administrator")
                    .role(Role.ADMIN)
                    .enabled(true)
                    .build();
            userRepository.save(admin);
            log.info("Seeded ADMIN user -> username: {}", adminUsername);
        }

        if (!userRepository.existsByUsername(userUsername)) {
            User user = User.builder()
                    .username(userUsername)
                    .password(passwordEncoder.encode(userPassword))
                    .fullName("Demo User")
                    .role(Role.USER)
                    .enabled(true)
                    .build();
            userRepository.save(user);
            log.info("Seeded USER user -> username: {}", userUsername);
        }
    }

    private void seedResources() {
        if (resourceRepository.count() > 0) {
            return;
        }

        resourceRepository.save(Resource.builder()
                .name("Conference Room A")
                .description("Large conference room with projector and whiteboard")
                .type(ResourceType.ROOM)
                .location("Building 1, Floor 2")
                .capacity(20)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Conference Room B")
                .description("Small meeting room ideal for 1:1s")
                .type(ResourceType.ROOM)
                .location("Building 1, Floor 3")
                .capacity(4)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Toyota Camry - Fleet Car 1")
                .description("Company sedan for business trips")
                .type(ResourceType.VEHICLE)
                .location("Parking Lot A")
                .capacity(4)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Projector - Epson EX9200")
                .description("Portable HD projector")
                .type(ResourceType.EQUIPMENT)
                .location("Storage Room 1")
                .capacity(1)
                .available(true)
                .build());

        log.info("Seeded {} sample resources", resourceRepository.count());
    }
}
