package com.rps;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class RPSApplicationTests {

    @Test
    void contextLoads() {
        // Verification that context starts up correctly with the 'test' profile active.
    }
}
