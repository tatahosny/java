package com.company.attendance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AttendanceApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AttendanceApiApplication.class, args);
    }
}
