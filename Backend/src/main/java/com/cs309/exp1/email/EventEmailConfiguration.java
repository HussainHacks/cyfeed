package com.cs309.exp1.email;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class EventEmailConfiguration {
    @Bean public Clock eventEmailClock() { return Clock.systemUTC(); }
}
