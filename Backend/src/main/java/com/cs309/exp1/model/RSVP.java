package com.cs309.exp1.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="rsvps",uniqueConstraints = @UniqueConstraint(columnNames = {"eventId", "userId"}))
@Getter
@Setter
@NoArgsConstructor

public class RSVP {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="eventId", nullable = false)
    private Long eventId;

    @Column(name="userId",nullable = false)
    private Long userId;

    @Column(name ="createdAt",nullable = false)
    private LocalDateTime createdAt;


    // Delivery state survives backend restarts and is scoped to this registration.
    // Existing registrations are not enrolled automatically when this feature is deployed.
    @Column(nullable=false, columnDefinition="boolean default false")
    private boolean emailRequested;
    @Column(nullable=false, columnDefinition="boolean default true")
    private boolean reminderEnabled = true;
    @Column(length=2048)
    private String lastNotifiedEvent;
    private java.time.Instant updateRetryAt;
    @Column(nullable=false, columnDefinition="integer default 0")
    private int updateAttempts;
    private java.time.LocalDateTime reminderAttemptForStart;
    private java.time.Instant confirmationSentAt;
    private java.time.LocalDateTime reminderSentForStart;
    private java.time.Instant confirmationRetryAt;
    private java.time.Instant reminderRetryAt;
    @Column(nullable = false, columnDefinition = "integer default 0")
    private int confirmationAttempts;
    @Column(nullable = false, columnDefinition = "integer default 0")
    private int reminderAttempts;

    public RSVP(Long eventId, Long userId, LocalDateTime createdAt) {
        this.eventId = eventId;
        this.userId = userId;
        this.createdAt = createdAt;
        this.emailRequested = true;
    }
}
