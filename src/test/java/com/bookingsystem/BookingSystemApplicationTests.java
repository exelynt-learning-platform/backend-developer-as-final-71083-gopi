package com.bookingsystem;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("h2")
class BookingSystemApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the Spring context starts correctly with the H2 in-memory profile.
    }
}
