package com.veryplace;

import org.springframework.boot.SpringApplication;

public class TestVeryplaceApplication {

    public static void main(String[] args) {
        SpringApplication.from(VeryplaceApplication::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
