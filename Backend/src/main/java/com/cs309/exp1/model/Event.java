package com.cs309.exp1.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * CyFeed Event Entity
 * Represents a campus event stored in the H2 database via JPA.
 */
@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String category;
    private String location;
    private int capacity;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    @Transient @JsonIgnore
    private boolean endTimeProvided;
    private boolean cancelled =false;
    private boolean startNotified = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name ="orgId")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    @JsonIgnore
    private Org org;

    @Transient
    private Long requestedOrgId;



    public Event() {
    }

    public Event(String name, String category, String location, int capacity, LocalDateTime startTime,boolean cancelled, boolean startNotified) {
        this.name = name;
        this.category = category;
        this.location = location;
        this.capacity = capacity;
        this.startTime = startTime;
        this.cancelled = cancelled;
        this.startNotified = startNotified;
    }

    public Org getOrg() {return org;}

    public void setOrg(Org org) {this.org = org;}

    public Long getOrgId() {return org != null ? org.getId() : null;}

    public void setOrgId(Long orgId) {this.requestedOrgId = orgId;};

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public LocalDateTime getStartTime(){ return startTime;}

    public void setStartTime(LocalDateTime startTime) {this.startTime = startTime;}

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime=endTime; this.endTimeProvided=true; }
    @JsonIgnore public boolean isEndTimeProvided() { return endTimeProvided; }

    public boolean isCancelled(){return cancelled;}

    public void setCancelled(boolean cancelled) {this.cancelled = cancelled;}

    public boolean isStartNotified() {return startNotified;}

    public void setStartNotified(boolean startNotified) {this.startNotified = startNotified;}



    @Override
    public String toString() {
        return "Event{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", location='" + location + '\'' +
                ", capacity=" + capacity +
                '}';
    }
}
