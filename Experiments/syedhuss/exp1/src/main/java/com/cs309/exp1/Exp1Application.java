package com.cs309.exp1;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.EventRepository;
import com.cs309.exp1.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * CyFeed Exp1Application
 * Main entry point launching Spring Boot backend with H2 database seed data.
 */
@SpringBootApplication
public class Exp1Application {

    public static void main(String[] args) {
        SpringApplication.run(Exp1Application.class, args);
    }

    @Bean
    CommandLineRunner initDatabase(EventRepository eventRepository, UserRepository userRepository) {
        return args -> {
            if (eventRepository.count() == 0) {
                eventRepository.save(new Event("Cyclone Fall Kickoff", "Party", "Central Campus", 150));
                eventRepository.save(new Event("CS 309 Exam Prep", "Study Group", "Parks Library", 20));
            }
            if (userRepository.count() == 0) {
                userRepository.save(new User("Syed Hussain", "syedhuss@iastate.edu", "password123", "Computer Science", "Backend Developer"));
                userRepository.save(new User("Alex Kukowski", "ak3@iastate.edu", "password456", "Software Engineering", "Team Member"));
            }
        };
    }
}
