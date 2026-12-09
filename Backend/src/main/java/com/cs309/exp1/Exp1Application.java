package com.cs309.exp1;

import com.cs309.exp1.model.DiscussionGroup;
import com.cs309.exp1.model.DiscussionPost;
import com.cs309.exp1.model.Event;
import com.cs309.exp1.model.GroupMember;
import com.cs309.exp1.model.Role;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.DiscussionGroupRepository;
import com.cs309.exp1.repository.DiscussionPostRepository;
import com.cs309.exp1.repository.EventRepository;
import com.cs309.exp1.repository.GroupMemberRepository;
import com.cs309.exp1.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.time.LocalDateTime;

/**
 * CyFeed Exp1Application
 * Main entry point launching Spring Boot backend with seed data.
 */
@SpringBootApplication
public class Exp1Application {

    public static void main(String[] args) {
        SpringApplication.run(Exp1Application.class, args);
    }

    @Bean
    CommandLineRunner initDatabase(EventRepository eventRepository,
                                  UserRepository userRepository,
                                  DiscussionGroupRepository groupRepository,
                                  GroupMemberRepository memberRepository,
                                  DiscussionPostRepository postRepository) {
        return args -> {
            if (eventRepository.count() == 0) {
                eventRepository.save(new Event("Cyclone Fall Kickoff", "Party", "Central Campus", 150, LocalDateTime.now().plusDays(1).withHour(18).withMinute(0).withSecond(0).withNano(0), false, false));
                eventRepository.save(new Event("CS 309 Exam Prep", "Study Group", "Parks Library", 20, LocalDateTime.now().plusDays(2).withHour(12).withMinute(30).withSecond(0).withNano(0), false, false));
            }

            User syed = null;
            User alex = null;
            if (userRepository.count() == 0) {
                syed = userRepository.save(new User("Syed Hussain", "syedhuss@iastate.edu", "password123", "Computer Science", "Backend Developer", Role.Admin));
                alex = userRepository.save(new User("Alex Kukowski", "ak3@iastate.edu", "password456", "Software Engineering", "Team Member", Role.Admin));
            } else {
                syed = userRepository.findAll().get(0);
                if (userRepository.findAll().size() > 1) {
                    alex = userRepository.findAll().get(1);
                }
            }

            // Seed initial Discussion Groups and Forum Posts if table is empty
            if (groupRepository.count() == 0 && syed != null) {
                DiscussionGroup csGroup = groupRepository.save(new DiscussionGroup(
                        "CS 309 Software Development",
                        "Official discussion group for CS 309 team projects, milestones, and questions.",
                        "Academics",
                        syed
                ));
                memberRepository.save(new GroupMember(csGroup, syed, "OWNER"));
                if (alex != null) {
                    memberRepository.save(new GroupMember(csGroup, alex, "MEMBER"));
                }

                postRepository.save(new DiscussionPost(
                        "Demo 3 Milestone Preparation",
                        "Make sure to test WebSocket group chat and verify database message persistence before the demo!",
                        csGroup,
                        syed
                ));

                DiscussionGroup cycloneGroup = groupRepository.save(new DiscussionGroup(
                        "Cyclone Athletics & Football",
                        "Discussion space for Cyclone game days, tailgates, and sports events.",
                        "Athletics",
                        syed
                ));
                memberRepository.save(new GroupMember(cycloneGroup, syed, "OWNER"));

                DiscussionGroup housingGroup = groupRepository.save(new DiscussionGroup(
                        "ISU Housing & Roommates",
                        "Find roommates, subleases, and campus housing discussions.",
                        "Housing",
                        (alex != null ? alex : syed)
                ));
                if (alex != null) {
                    memberRepository.save(new GroupMember(housingGroup, alex, "OWNER"));
                }
            }
        };
    }
}
