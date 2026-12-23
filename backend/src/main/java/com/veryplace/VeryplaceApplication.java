package com.veryplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// Turns off Spring's default user. Without this, Spring creates a user named "user"
// at every start and prints its password in the logs. Our users come from the accounts table.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class VeryplaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(VeryplaceApplication.class, args);
    }
}
